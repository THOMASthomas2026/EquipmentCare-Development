package com.equipmentcare.database;

import com.equipmentcare.model.Models.PreventiveMaintenanceLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for preventive maintenance schedules and service completion logs.
 *
 * <p>A log starts as a planned job with the status "Scheduled" and becomes a service record when it
 * is completed. A job that was not planned can also be saved directly as completed.</p>
 *
 * <p>Each public method opens its own connection with {@link Database#getConnection()} and closes
 * it before it returns. This class does not check whether the values are valid or whether the user
 * is allowed to make the change. The caller must do this first.</p>
 */
public class PreventiveMaintenanceDAO {

    /**
     * Shared start of every query that reads logs. It adds the name and location of the equipment and
     * the name of the technician.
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
     * Saves a new preventive maintenance log and stores the generated ID in the given object.
     *
     * <p>This does not change the maintenance dates of the equipment.</p>
     *
     * @param log the log to save; its current ID is ignored and its scheduled date must not be
     *         {@code null}
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs, for example because the equipment does not exist
     *         or the status is not allowed
     */
    public PreventiveMaintenanceLog insert(PreventiveMaintenanceLog log) throws SQLException {
        String sql = """
                INSERT INTO preventive_maintenance_logs
                    (equipment_id, technician_id, scheduled_date, completed_date, summary, notes, cost, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, log);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    log.setId(keys.getInt(1));
                }
            }
            return log;
        }
    }

    /**
     * Atomically marks a scheduled preventive maintenance task completed (or logs an ad-hoc completion)
     * and updates the equipment's last/next maintenance dates in a single transaction.
     *
     * <p>If an existing log ID is given, that log is updated. Otherwise a new completed log is added,
     * with the completed date also used as its scheduled date.</p>
     *
     * <p>This method does not check that the existing log is found, that it is still scheduled, or that
     * it belongs to the given equipment. The caller must check this first.</p>
     *
     * @param existingLogId the ID of the log to complete; {@code null}, zero or a negative number adds
     *         a new log
     * @param equipmentId the ID of the equipment whose maintenance dates are updated
     * @param technicianId the ID of the technician who did the work; {@code null} keeps the technician
     *         of an existing log and leaves a new log without one
     * @param summary the summary of the work; must not be {@code null}
     * @param notes the notes about the work; {@code null} is saved as an empty string
     * @param cost the cost of the work
     * @param completedDate the date when the work was completed; must not be {@code null}
     * @param nextMaintenanceDate the next maintenance date of the equipment; {@code null} removes the
     *         current one
     * @throws SQLException if a database error occurs; the changes are rolled back
     */
    public void completePreventiveMaintenance(Integer existingLogId, int equipmentId, Integer technicianId,
                                              String summary, String notes, double cost,
                                              LocalDate completedDate, LocalDate nextMaintenanceDate) throws SQLException {
        Connection conn = Database.getConnection();
        try {
            conn.setAutoCommit(false);
            if (existingLogId != null && existingLogId > 0) {
                String updateLog = """
                        UPDATE preventive_maintenance_logs
                        SET technician_id = COALESCE(?, technician_id),
                            completed_date = ?,
                            summary = ?,
                            notes = ?,
                            cost = ?,
                            status = 'Completed'
                        WHERE id = ?;
                        """;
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
                    ps.executeUpdate();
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

            String updateEq = """
                    UPDATE equipment
                    SET last_maintenance_date = ?,
                        next_maintenance_date = ?
                    WHERE id = ?;
                    """;
            try (PreparedStatement ps = conn.prepareStatement(updateEq)) {
                ps.setString(1, completedDate.toString());
                if (nextMaintenanceDate != null) {
                    ps.setString(2, nextMaintenanceDate.toString());
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                ps.setInt(3, equipmentId);
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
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
     * Deletes a preventive maintenance log. The maintenance dates of the equipment do not change.
     *
     * @param id the ID of the log to delete
     * @return {@code true} if the log was deleted; {@code false} if no log has this ID
     * @throws SQLException if a database error occurs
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
     * Gets the preventive maintenance logs of all equipment and all technicians.
     *
     * @return the logs, with scheduled jobs first and then ordered by scheduled date, earliest first
     * @throws SQLException if a database error occurs
     */
    public List<PreventiveMaintenanceLog> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY CASE WHEN pm.status = 'Scheduled' THEN 0 ELSE 1 END, pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, null);
    }

    /**
     * Finds the preventive maintenance logs of an equipment item.
     *
     * @param equipmentId the ID of the equipment
     * @return the matching logs, newest first
     * @throws SQLException if a database error occurs
     */
    public List<PreventiveMaintenanceLog> findByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.equipment_id = ? ORDER BY pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Finds the preventive maintenance logs that are assigned to a technician.
     *
     * @param technicianId the ID of the technician
     * @return the matching logs with any status, ordered by scheduled date, earliest first
     * @throws SQLException if a database error occurs
     */
    public List<PreventiveMaintenanceLog> findByTechnicianId(int technicianId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.technician_id = ? ORDER BY pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, technicianId));
    }

    /**
     * Sets the parameters of a query before it is run.
     */
    @FunctionalInterface
    private interface Binder {
        /**
         * Sets the parameters of the statement.
         *
         * @param ps the statement to fill in
         * @throws SQLException if a parameter cannot be set
         */
        void bind(PreparedStatement ps) throws SQLException;
    }

    /**
     * Runs a query and converts every row to a preventive maintenance log.
     *
     * @param sql the query to run
     * @param binder sets the parameters of the query, or {@code null} if it has none
     * @return the logs in the order of the query
     * @throws SQLException if a database error occurs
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
     * Fills in the eight parameters of the insert statement.
     *
     * <p>The order must match the columns in {@link #insert(PreventiveMaintenanceLog)}.</p>
     *
     * @param ps the statement to fill in
     * @param log the log that provides the values; its scheduled date must not be {@code null}
     * @throws SQLException if a parameter cannot be set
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
     * Creates a preventive maintenance log from the current row of a result.
     *
     * @param rs the result of a {@link #BASE_SELECT} query, already placed on the row to read
     * @return a new log with the values of the row
     * @throws SQLException if a column cannot be read
     * @throws java.time.format.DateTimeParseException if a stored date is not valid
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

        String sched = rs.getString("scheduled_date");
        log.setScheduledDate(sched != null && !sched.isBlank() ? LocalDate.parse(sched) : null);
        String comp = rs.getString("completed_date");
        log.setCompletedDate(comp != null && !comp.isBlank() ? LocalDate.parse(comp) : null);

        log.setSummary(rs.getString("summary"));
        log.setNotes(rs.getString("notes"));
        log.setCost(rs.getDouble("cost"));
        log.setStatus(rs.getString("status"));
        return log;
    }
}
