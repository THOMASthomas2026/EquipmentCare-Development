package com.equipmentcare.database;

import com.equipmentcare.model.Models.Technician;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD and workload queries on the technicians table.
 *
 * <p>An <strong>active task</strong> is a maintenance request that is assigned to the technician
 * and has the status "Assigned" or "In Progress". Preventive maintenance jobs are not counted.</p>
 *
 * <p>Each public method opens its own connection with {@link Database#getConnection()} and closes
 * it before it returns. This class does not check whether the values are valid or whether the user
 * is allowed to make the change. The caller must do this first.</p>
 */
public class TechnicianDAO {

    /**
     * Shared start of every query that reads technicians. It adds the profile photo of the linked user
     * account and the number of active tasks.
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
     * Saves a new technician and stores the generated ID in the given object.
     *
     * <p>The profile photo is not saved, because it belongs to the linked user account.</p>
     *
     * @param technician the technician to save; its current ID is ignored
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs
     */
    public Technician insert(Technician technician) throws SQLException {
        String sql = """
                INSERT INTO technicians (full_name, specialization, phone_number, availability_status, email, active)
                VALUES (?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, technician);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    technician.setId(keys.getInt(1));
                }
            }
            return technician;
        }
    }

    /**
     * Saves the values of an existing technician. The technician is found by its ID.
     *
     * <p>The profile photo is not saved, because it belongs to the linked user account.</p>
     *
     * @param technician the technician with its ID and new values
     * @return {@code true} if the technician was updated; {@code false} if no technician has this ID
     * @throws SQLException if a database error occurs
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
     * Activates or deactivates a technician.
     *
     * <p>Only the active flag changes. The tasks and the linked user account stay as they are.</p>
     *
     * @param id the ID of the technician
     * @param active {@code true} to activate the technician; {@code false} to deactivate
     * @return {@code true} if the technician was updated; {@code false} if no technician has this ID
     * @throws SQLException if a database error occurs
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
     * <p>The database keeps the maintenance requests, repair records, preventive maintenance logs and
     * user account that are linked to the technician, but removes the link. The status of the requests
     * does not change. To keep the links, use {@link #setActive(int, boolean)} instead.</p>
     *
     * @param id the ID of the technician to delete
     * @return {@code true} if the technician was deleted; {@code false} if no technician has this ID
     * @throws SQLException if a database error occurs
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM technicians WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Finds a technician by its ID.
     *
     * @param id the ID to look for
     * @return the matching technician, or {@code null} if there is none
     * @throws SQLException if a database error occurs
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
     * Gets all technicians, including those that are not active.
     *
     * @return the technicians ordered by full name, or an empty list if there are none
     * @throws SQLException if a database error occurs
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
     * Gets the active technicians that have the availability "Available".
     *
     * @return the available technicians ordered by full name, or an empty list if there are none
     * @throws SQLException if a database error occurs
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
     * Counts all technicians, including those that are not active.
     *
     * @return the number of technicians
     * @throws SQLException if a database error occurs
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
     * Counts the active technicians that have a given availability.
     *
     * @param availabilityStatus the exact availability to match (for example "Available")
     * @return the number of matching technicians
     * @throws SQLException if a database error occurs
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
     * Counts the active tasks of a technician.
     *
     * @param technicianId the ID of the technician
     * @return the number of requests with the status "Assigned" or "In Progress"
     * @throws SQLException if a database error occurs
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
     * Fills in parameters 1 to 6 of an insert or update statement.
     *
     * <p>The order must match the columns in {@link #insert(Technician)} and
     * {@link #update(Technician)}.</p>
     *
     * @param ps the statement to fill in
     * @param technician the technician that provides the values
     * @throws SQLException if a parameter cannot be set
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
     * Creates a technician from the current row of a result.
     *
     * @param rs the result of a {@link #BASE_SELECT} query, already placed on the row to read
     * @return a new technician with the values of the row
     * @throws SQLException if a column cannot be read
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
