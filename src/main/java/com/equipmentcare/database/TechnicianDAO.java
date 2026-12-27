package com.equipmentcare.database;

import com.equipmentcare.model.Models.Technician;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves, finds, changes and deletes technicians, and counts their work.
 *
 * <p>An <strong>active task</strong> is a maintenance request given to the technician that is
 * "Assigned" or "In Progress". Preventive maintenance jobs are not counted.</p>
 *
 * <p>Every method opens its own connection and closes it when it is done. These methods do not check
 * that the values make sense or that the user is allowed to make the change. Do that before calling
 * them.</p>
 */
public class TechnicianDAO {

    /** How the "last updated" time of a request is written, for example 2026-01-31 14:05. */
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * The first part of every search. It also fetches the profile photo from the technician's user account
     * and the number of active tasks.
     */
    private static final String BASE_SELECT = """
            SELECT t.id, t.full_name, t.specialization, t.phone_number, t.availability_status,
                   COALESCE(t.email, '') AS email, COALESCE(t.active, 1) AS active,
                   COALESCE(u.profile_photo_path, '') AS profile_photo_path,
                   (SELECT COUNT(*) FROM maintenance_requests mr
                    WHERE mr.technician_id = t.id AND mr.status IN ('Assigned', 'In Progress')) AS active_task_count
            FROM technicians t
            LEFT JOIN users u ON u.technician_id = t.id
            """;

    /**
     * Saves a new technician and gives them an ID number. The profile photo is not saved here, because it
     * belongs to the user account.
     *
     * @param technician the technician to save; any ID they already have is ignored
     * @return the same object, now with its new ID
     * @throws SQLException if the technician cannot be saved
     */
    public Technician insert(Technician technician) throws SQLException {
        String sql = """
                INSERT INTO technicians (full_name, specialization, phone_number, availability_status, email, active)
                VALUES (?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, technician);
            ps.executeUpdate();

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
                if (rs.next()) {
                    technician.setId(rs.getInt(1));
                }
            }
            return technician;
        }
    }

    /**
     * Saves changes to a technician. The profile photo is not saved here.
     *
     * @param technician the technician, with their ID and new values
     * @return {@code true} if it was saved; {@code false} if no technician has this ID
     * @throws SQLException if the technician cannot be saved
     */
    public boolean update(Technician technician) throws SQLException {
        String sql = """
                UPDATE technicians
                SET full_name = ?, specialization = ?, phone_number = ?, availability_status = ?,
                    email = ?, active = ?
                WHERE id = ?;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, technician);
            ps.setInt(7, technician.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Marks a technician as active or not active. Their tasks and user account do not change.
     *
     * @param id the ID of the technician
     * @param active {@code true} for active
     * @return {@code true} if it was saved; {@code false} if no technician has this ID
     * @throws SQLException if it cannot be saved
     */
    public boolean setActive(int id, boolean active) throws SQLException {
        String sql = "UPDATE technicians SET active = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a technician.
     *
     * <p>Their unfinished requests (Assigned or In Progress) go back to "Pending" so that someone else can
     * be given them. Both changes are saved together.</p>
     *
     * <p><strong>Their name is removed from past work.</strong> Requests, repair records, preventive
     * maintenance jobs and the user account are kept, but no longer point to a technician. To keep that
     * history, use {@link #setActive(int, boolean)} instead.</p>
     *
     * @param id the ID of the technician
     * @return {@code true} if they were deleted; {@code false} if no technician has this ID
     * @throws SQLException if they cannot be deleted; nothing is changed
     */
    public boolean delete(int id) throws SQLException {
        String releaseSql = """
                UPDATE maintenance_requests
                SET status = 'Pending', assigned_date = NULL, updated_at = ?
                WHERE technician_id = ? AND status IN ('Assigned', 'In Progress');
                """;
        String deleteSql = "DELETE FROM technicians WHERE id = ?;";

        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement release = conn.prepareStatement(releaseSql);
                 PreparedStatement delete = conn.prepareStatement(deleteSql)) {
                release.setString(1, LocalDateTime.now().format(TS_FMT));
                release.setInt(2, id);
                release.executeUpdate();

                delete.setInt(1, id);
                boolean deleted = delete.executeUpdate() > 0;
                conn.commit();
                return deleted;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Finds one technician by their ID.
     *
     * @param id the ID to look for
     * @return the technician, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public Technician findById(int id) throws SQLException {
        String sql = BASE_SELECT + " WHERE t.id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * Gets all technicians, active or not.
     *
     * @return the technicians in name order, which is an empty list if there are none
     * @throws SQLException if the database cannot be read
     */
    public List<Technician> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY t.full_name ASC;";
        List<Technician> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    /**
     * Gets the active technicians who are marked "Available".
     *
     * @return the technicians in name order
     * @throws SQLException if the database cannot be read
     */
    public List<Technician> findAvailable() throws SQLException {
        String sql = BASE_SELECT
                + " WHERE t.availability_status = 'Available' AND COALESCE(t.active, 1) = 1 ORDER BY t.full_name ASC;";
        List<Technician> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    /**
     * Counts all technicians, active or not.
     *
     * @return the number of technicians
     * @throws SQLException if the database cannot be read
     */
    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM technicians;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Counts the active technicians with a certain availability.
     *
     * @param availabilityStatus written exactly as saved, for example "Available"
     * @return the number of technicians
     * @throws SQLException if the database cannot be read
     */
    public int countByAvailability(String availabilityStatus) throws SQLException {
        String sql = "SELECT COUNT(*) FROM technicians WHERE availability_status = ? AND COALESCE(active, 1) = 1;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, availabilityStatus);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Counts a technician's active tasks.
     *
     * @param technicianId the ID of the technician
     * @return the number of requests that are "Assigned" or "In Progress"
     * @throws SQLException if the database cannot be read
     */
    public int countActiveRequestsForTechnician(int technicianId) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM maintenance_requests
                WHERE technician_id = ? AND status IN ('Assigned', 'In Progress');
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, technicianId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Puts a technician's values into a save command, in positions 1 to 6.
     *
     * @param ps the command to fill in
     * @param technician the technician being saved
     * @throws SQLException if a value cannot be set
     */
    private void bindParams(PreparedStatement ps, Technician technician) throws SQLException {
        ps.setString(1, technician.getFullName().trim());
        ps.setString(2, technician.getSpecialization().trim());
        ps.setString(3, technician.getPhoneNumber().trim());
        ps.setString(4, technician.getAvailabilityStatus().trim());
        ps.setString(5, technician.getEmail() == null ? "" : technician.getEmail().trim());
        ps.setInt(6, technician.isActive() ? 1 : 0);
    }

    /**
     * Turns one row from the database into a technician.
     *
     * @param rs the results, positioned on the row to read
     * @return the technician
     * @throws SQLException if the row cannot be read
     */
    private Technician mapRow(ResultSet rs) throws SQLException {
        Technician tech = new Technician(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("specialization"),
                rs.getString("phone_number"),
                rs.getString("availability_status")
        );
        tech.setEmail(rs.getString("email"));
        tech.setActive(rs.getInt("active") == 1);
        tech.setActiveTaskCount(rs.getInt("active_task_count"));
        tech.setProfilePhotoPath(rs.getString("profile_photo_path"));
        return tech;
    }
}
