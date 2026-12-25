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
 */
public class PreventiveMaintenanceDAO {

    private static final String BASE_SELECT = """
            SELECT pm.id, pm.equipment_id, e.name AS equipment_name, e.location AS equipment_location,
                   pm.technician_id, t.full_name AS technician_name,
                   pm.scheduled_date, pm.completed_date, pm.summary,
                   COALESCE(pm.notes, '') AS notes, pm.cost, pm.status
            FROM preventive_maintenance_logs pm
            JOIN equipment e ON pm.equipment_id = e.id
            LEFT JOIN technicians t ON pm.technician_id = t.id
            """;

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

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM preventive_maintenance_logs WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<PreventiveMaintenanceLog> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY CASE WHEN pm.status = 'Scheduled' THEN 0 ELSE 1 END, pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, null);
    }

    public List<PreventiveMaintenanceLog> findByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.equipment_id = ? ORDER BY pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, equipmentId));
    }

    public List<PreventiveMaintenanceLog> findByTechnicianId(int technicianId) throws SQLException {
        String sql = BASE_SELECT + " WHERE pm.technician_id = ? ORDER BY pm.scheduled_date ASC, pm.id DESC;";
        return query(sql, ps -> ps.setInt(1, technicianId));
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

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
