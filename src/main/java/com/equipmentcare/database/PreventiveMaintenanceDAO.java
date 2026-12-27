package com.equipmentcare.database;

import com.equipmentcare.model.Models.PreventiveMaintenanceLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Saves and finds records of preventive maintenance: routine work done to stop equipment breaking.
 *
 * <p>A job starts as "Scheduled" and becomes "Completed" once the work is done. Work that was never
 * scheduled can be saved as completed straight away.</p>
 *
 * <p>Every method opens its own connection and closes it when it is done. These methods do not check
 * that the user is allowed to make the change. Do that before calling them.</p>
 */
public class PreventiveMaintenanceDAO {

    /** Records problems found in the saved data. */
    private static final Logger LOGGER = Logger.getLogger(PreventiveMaintenanceDAO.class.getName());

    /**
     * The first part of every search. It also fetches the equipment's name and location and the
     * technician's name.
     */
    private static final String BASE_SELECT = """
            SELECT pm.id, pm.equipment_id, e.name AS equipment_name, e.location AS equipment_location,
                   pm.technician_id, t.full_name AS technician_name,
                   pm.scheduled_date, pm.completed_date, pm.summary,
                   COALESCE(pm.notes, '') AS notes, pm.cost, pm.status
            FROM preventive_maintenance_logs pm
            JOIN equipment e ON pm.equipment_id = e.id
            LEFT JOIN technicians t ON pm.technician_id = t.id
            """;

    /**
     * Saves a new job and gives it an ID number. The equipment's maintenance dates do not change.
     *
     * @param log the job to save; it needs a scheduled date, a summary and a status
     * @return the same object, now with its new ID
     * @throws SQLException if it cannot be saved, for example because the equipment does not exist
     */
    public PreventiveMaintenanceLog insert(PreventiveMaintenanceLog log) throws SQLException {
        String sql = """
                INSERT INTO preventive_maintenance_logs
                    (equipment_id, technician_id, scheduled_date, completed_date, summary, notes, cost, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, log);
            ps.executeUpdate();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
                if (rs.next()) {
                    log.setId(rs.getInt(1));
                }
            }
            return log;
        }
    }

    /**
     * Records that maintenance has been done and updates the equipment's maintenance dates. Both changes
     * are saved together: if one fails, neither is kept.
     *
     * <ul>
     *   <li>Only a job that is still "Scheduled", for the same equipment, can be completed.</li>
     *   <li>If you record older work than the last maintenance on file, the equipment's dates do not
     *       change.</li>
     *   <li>If you give no next date, a later planned date is kept. The date of the job just completed is
     *       removed.</li>
     * </ul>
     *
     * @param existingLogId the scheduled job being completed; {@code null}, zero or less records work that
     *         was not scheduled
     * @param equipmentId the ID of the equipment
     * @param technicianId who did the work; {@code null} keeps the technician already on the job
     * @param summary a short description of the work; cannot be {@code null}
     * @param notes extra notes; may be {@code null}
     * @param cost what the work cost
     * @param completedDate the day the work was done; cannot be {@code null}
     * @param nextMaintenanceDate the day the work is next due, or {@code null}
     * @throws SQLException if the job cannot be completed or saved; nothing is changed
     */
    public void completePreventiveMaintenance(Integer existingLogId, int equipmentId, Integer technicianId,
                                              String summary, String notes, double cost,
                                              LocalDate completedDate, LocalDate nextMaintenanceDate) throws SQLException {
        Connection conn = Database.getConnection();
        try {
            conn.setAutoCommit(false);
            String scheduledDate = null;
            if (existingLogId != null && existingLogId > 0) {
                String updateLog = """
                        UPDATE preventive_maintenance_logs
                        SET technician_id = COALESCE(?, technician_id),
                            completed_date = ?,
                            summary = ?,
                            notes = ?,
                            cost = ?,
                            status = 'Completed'
                        WHERE id = ? AND equipment_id = ? AND status = 'Scheduled';
                        """;
                scheduledDate = findScheduledDate(conn, existingLogId);
                try (PreparedStatement ps = conn.prepareStatement(updateLog)) {
                    if (technicianId != null) {
                        ps.setInt(1, technicianId);
                    } else {
                        ps.setNull(1, Types.INTEGER);
                    }
                    ps.setString(2, completedDate.toString());
                    ps.setString(3, summary.trim());
                    ps.setString(4, notes == null ? "" : notes.trim());
                    ps.setDouble(5, cost);
                    ps.setInt(6, existingLogId);
                    ps.setInt(7, equipmentId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("This job cannot be completed. It may already be completed "
                                + "or cancelled, or belong to other equipment.");
                    }
                }
            } else {
                String insertLog = """
                        INSERT INTO preventive_maintenance_logs
                            (equipment_id, technician_id, scheduled_date, completed_date, summary, notes, cost, status)
                        VALUES (?, ?, ?, ?, ?, ?, ?, 'Completed');
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertLog)) {
                    ps.setInt(1, equipmentId);
                    if (technicianId != null) {
                        ps.setInt(2, technicianId);
                    } else {
                        ps.setNull(2, Types.INTEGER);
                    }
                    ps.setString(3, completedDate.toString());
                    ps.setString(4, completedDate.toString());
                    ps.setString(5, summary.trim());
                    ps.setString(6, notes == null ? "" : notes.trim());
                    ps.setDouble(7, cost);
                    ps.executeUpdate();
                }
            }

            // Column names on the right-hand side hold the values from before this update.
            String updateEq = """
                    UPDATE equipment
                    SET last_maintenance_date =
                            CASE WHEN date(last_maintenance_date) = last_maintenance_date
                                      AND last_maintenance_date > ?1
                                 THEN last_maintenance_date ELSE ?1 END,
                        next_maintenance_date =
                            CASE WHEN date(last_maintenance_date) = last_maintenance_date
                                      AND last_maintenance_date > ?1
                                 THEN next_maintenance_date
                                 WHEN ?2 IS NOT NULL THEN ?2
                                 WHEN date(next_maintenance_date) = next_maintenance_date
                                      AND next_maintenance_date > ?1
                                      AND next_maintenance_date IS NOT ?3
                                 THEN next_maintenance_date
                                 ELSE NULL END
                    WHERE id = ?4;
                    """;
            try (PreparedStatement ps = conn.prepareStatement(updateEq)) {
                ps.setString(1, completedDate.toString());
                if (nextMaintenanceDate != null) {
                    ps.setString(2, nextMaintenanceDate.toString());
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                ps.setString(3, scheduledDate);
                ps.setInt(4, equipmentId);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("The equipment no longer exists.");
                }
            }

            conn.commit();
        } catch (SQLException | RuntimeException e) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            throw e;
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            conn.close();
        }
    }

    /**
     * Deletes a job. The equipment's maintenance dates do not change.
     *
     * @param id the ID of the job
     * @return {@code true} if it was deleted; {@code false} if no job has this ID
     * @throws SQLException if it cannot be deleted
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM preventive_maintenance_logs WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Gets every job for all equipment and technicians.
     *
     * @return scheduled jobs first, then the rest, each with the earliest date first
     * @throws SQLException if the database cannot be read
     */
    public List<PreventiveMaintenanceLog> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY CASE WHEN pm.status = 'Scheduled' THEN 0 ELSE 1 END, pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, null);
    }

    /**
     * Gets the jobs for one piece of equipment.
     *
     * @param equipmentId the ID of the equipment
     * @return the jobs, newest first
     * @throws SQLException if the database cannot be read
     */
    public List<PreventiveMaintenanceLog> findByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.equipment_id = ? ORDER BY pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Gets the jobs given to one technician, whatever their status.
     *
     * @param technicianId the ID of the technician
     * @return the jobs, earliest scheduled date first
     * @throws SQLException if the database cannot be read
     */
    public List<PreventiveMaintenanceLog> findByTechnicianId(int technicianId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.technician_id = ? ORDER BY pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, technicianId));
    }

    /** Fills in the values of a search before it runs. */
    @FunctionalInterface
    private interface Binder {
        /**
         * Fills in the values.
         *
         * @param ps the search command
         * @throws SQLException if a value cannot be set
         */
        void bind(PreparedStatement ps) throws SQLException;
    }

    /**
     * Runs a search and returns the jobs found.
     *
     * @param sql the search
     * @param binder fills in the values, or {@code null} if there are none
     * @return the jobs
     * @throws SQLException if the database cannot be read
     */
    private List<PreventiveMaintenanceLog> query(String sql, Binder binder) throws SQLException {
        List<PreventiveMaintenanceLog> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    /**
     * Puts a job's values into the save command.
     *
     * @param ps the command to fill in
     * @param log the job being saved
     * @throws SQLException if a value cannot be set
     */
    private void bindParams(PreparedStatement ps, PreventiveMaintenanceLog log) throws SQLException {
        ps.setInt(1, log.getEquipmentId());
        if (log.getTechnicianId() != null) {
            ps.setInt(2, log.getTechnicianId());
        } else {
            ps.setNull(2, Types.INTEGER);
        }
        ps.setString(3, log.getScheduledDate().toString());
        if (log.getCompletedDate() != null) {
            ps.setString(4, log.getCompletedDate().toString());
        } else {
            ps.setNull(4, Types.VARCHAR);
        }
        ps.setString(5, log.getSummary().trim());
        ps.setString(6, log.getNotes() == null ? "" : log.getNotes().trim());
        ps.setDouble(7, log.getCost());
        ps.setString(8, log.getStatus().trim());
    }

    /**
     * Gets the scheduled date of a job, as saved.
     *
     * @param conn the connection to use
     * @param logId the ID of the job
     * @return the date text, or {@code null} if there is no such job
     * @throws SQLException if the database cannot be read
     */
    private String findScheduledDate(Connection conn, int logId) throws SQLException {
        String sql = "SELECT scheduled_date FROM preventive_maintenance_logs WHERE id = ?;";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, logId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /**
     * Reads a saved date. A damaged date is logged and treated as empty, so that one bad value does not
     * stop a whole list from loading.
     *
     * @param dateText the saved text; may be {@code null}
     * @return the date, or {@code null} if there is none or it cannot be read
     */
    private LocalDate parseDate(String dateText) {
        if (dateText == null || dateText.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateText.trim());
        } catch (DateTimeParseException e) {
            LOGGER.warning("Ignoring a date that cannot be read: " + dateText);
            return null;
        }
    }

    /**
     * Turns one row from the database into a job.
     *
     * @param rs the results, positioned on the row to read
     * @return the job
     * @throws SQLException if the row cannot be read
     */
    private PreventiveMaintenanceLog mapRow(ResultSet rs) throws SQLException {
        PreventiveMaintenanceLog log = new PreventiveMaintenanceLog();
        log.setId(rs.getInt("id"));
        log.setEquipmentId(rs.getInt("equipment_id"));
        log.setEquipmentName(rs.getString("equipment_name"));
        log.setEquipmentLocation(rs.getString("equipment_location"));

        int rawTechId = rs.getInt("technician_id");
        log.setTechnicianId(rs.wasNull() ? null : rawTechId);
        log.setTechnicianName(rs.getString("technician_name"));

        log.setScheduledDate(parseDate(rs.getString("scheduled_date")));
        log.setCompletedDate(parseDate(rs.getString("completed_date")));

        log.setSummary(rs.getString("summary"));
        log.setNotes(rs.getString("notes"));
        log.setCost(rs.getDouble("cost"));
        log.setStatus(rs.getString("status"));
        return log;
    }
}
