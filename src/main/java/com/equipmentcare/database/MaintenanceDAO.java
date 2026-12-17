package com.equipmentcare.database;

import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for maintenance requests, repair records, and maintenance analytics.
 */
public class MaintenanceDAO {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String BASE_REQUEST_SELECT = """
            SELECT mr.id, mr.equipment_id, e.name AS equipment_name,
                   COALESCE(mr.fault_title, '') AS fault_title,
                   mr.problem_description,
                   CASE WHEN COALESCE(mr.location, '') <> '' THEN mr.location ELSE e.location END AS location,
                   mr.priority, mr.request_date, mr.due_date, mr.assigned_date, mr.started_date, mr.resolved_date,
                   COALESCE(mr.updated_at, '') AS updated_at,
                   mr.technician_id, t.full_name AS technician_name,
                   mr.submitted_by_user_id, u.full_name AS submitted_by_name,
                   mr.status,
                   COALESCE(mr.resolution_summary, '') AS resolution_summary
            FROM maintenance_requests mr
            JOIN equipment e ON mr.equipment_id = e.id
            LEFT JOIN technicians t ON mr.technician_id = t.id
            LEFT JOIN users u ON mr.submitted_by_user_id = u.id
            """;

    private static final String BASE_RECORD_SELECT = """
            SELECT r.id, r.request_id, e.name AS equipment_name,
                   r.technician_id, t.full_name AS technician_name,
                   COALESCE(r.inspection_findings, '') AS inspection_findings,
                   COALESCE(r.fault_diagnosis, '') AS fault_diagnosis,
                   r.action_taken,
                   COALESCE(r.parts_used, '') AS parts_used,
                   COALESCE(r.requester_notes, '') AS requester_notes,
                   r.completion_date, r.cost
            FROM maintenance_records r
            JOIN maintenance_requests mr ON r.request_id = mr.id
            JOIN equipment e ON mr.equipment_id = e.id
            LEFT JOIN technicians t ON r.technician_id = t.id
            """;

    public MaintenanceRequest insertRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                INSERT INTO maintenance_requests
                    (equipment_id, fault_title, problem_description, location, priority, request_date,
                     due_date, assigned_date, started_date, resolved_date, updated_at,
                     technician_id, submitted_by_user_id, status, resolution_summary)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;

        if (request.getUpdatedAt() == null || request.getUpdatedAt().isBlank()) {
            request.setUpdatedAt(LocalDateTime.now().format(TS_FMT));
        }

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindRequestParams(ps, request);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    request.setId(keys.getInt(1));
                }
            }
            return request;
        }
    }

    public boolean updateRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                UPDATE maintenance_requests
                SET equipment_id = ?, fault_title = ?, problem_description = ?, location = ?,
                    priority = ?, request_date = ?, due_date = ?, assigned_date = ?, started_date = ?,
                    resolved_date = ?, updated_at = ?, technician_id = ?, submitted_by_user_id = ?,
                    status = ?, resolution_summary = ?
                WHERE id = ?;
                """;

        request.setUpdatedAt(LocalDateTime.now().format(TS_FMT));

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindRequestParams(ps, request);
            ps.setInt(16, request.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateRequestStatusAndTimestamps(int requestId, String status, LocalDate startedDate,
                                                    LocalDate resolvedDate, String resolutionSummary) throws SQLException {
        String sql = """
                UPDATE maintenance_requests
                SET status = ?,
                    started_date = COALESCE(?, started_date),
                    resolved_date = COALESCE(?, resolved_date),
                    resolution_summary = CASE WHEN ? <> '' THEN ? ELSE resolution_summary END,
                    updated_at = ?
                WHERE id = ?;
                """;
        String summary = resolutionSummary == null ? "" : resolutionSummary.trim();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim());
            setNullableDate(ps, 2, startedDate);
            setNullableDate(ps, 3, resolvedDate);
            ps.setString(4, summary);
            ps.setString(5, summary);
            ps.setString(6, LocalDateTime.now().format(TS_FMT));
            ps.setInt(7, requestId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateRequestStatusOnly(int requestId, String status) throws SQLException {
        LocalDate started = "In Progress".equalsIgnoreCase(status) ? LocalDate.now() : null;
        LocalDate resolved = "Resolved".equalsIgnoreCase(status) ? LocalDate.now() : null;
        return updateRequestStatusAndTimestamps(requestId, status, started, resolved, "");
    }

    public boolean deleteRequest(int id) throws SQLException {
        String sql = "DELETE FROM maintenance_requests WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public MaintenanceRequest findRequestById(int id) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRequestRow(rs) : null;
            }
        }
    }

    public List<MaintenanceRequest> findAllRequests() throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC;";
        return queryRequests(sql, null);
    }

    public List<MaintenanceRequest> findRequestsByStatus(String status) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.status = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setString(1, status));
    }

    public List<MaintenanceRequest> findRequestsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.equipment_id = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setInt(1, equipmentId));
    }

    public List<MaintenanceRequest> findRequestsByTechnician(int technicianId, String status) throws SQLException {
        boolean hasStatus = status != null && !status.isBlank() && !"All".equalsIgnoreCase(status);
        String sql = BASE_REQUEST_SELECT
                + (hasStatus ? " WHERE mr.technician_id = ? AND mr.status = ?" : " WHERE mr.technician_id = ?")
                + " ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> {
            ps.setInt(1, technicianId);
            if (hasStatus) {
                ps.setString(2, status);
            }
        });
    }

    public List<MaintenanceRequest> findRequestsBySubmitter(int userId, String status) throws SQLException {
        boolean hasStatus = status != null && !status.isBlank() && !"All".equalsIgnoreCase(status);
        String sql = BASE_REQUEST_SELECT
                + (hasStatus ? " WHERE mr.submitted_by_user_id = ? AND mr.status = ?" : " WHERE mr.submitted_by_user_id = ?")
                + " ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> {
            ps.setInt(1, userId);
            if (hasStatus) {
                ps.setString(2, status);
            }
        });
    }

    public List<MaintenanceRequest> findRecentRequests(int limit) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC LIMIT ?;";
        return queryRequests(sql, ps -> ps.setInt(1, limit));
    }

    public int countAllRequests() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countRequestsByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE status = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countRequestsByPriority(String priority) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE priority = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, priority);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public Map<String, Integer> countRequestsGroupedByStatus() throws SQLException {
        String sql = "SELECT status, COUNT(*) AS cnt FROM maintenance_requests GROUP BY status ORDER BY cnt DESC;";
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    public List<EquipmentBreakdownStat> findEquipmentBreakdownStats(int limit) throws SQLException {
        String sql = """
                SELECT e.id, e.name, e.serial_number, e.category,
                       COUNT(mr.id) AS request_count,
                       SUM(CASE WHEN mr.status IN ('Pending', 'Assigned', 'In Progress') THEN 1 ELSE 0 END) AS open_count
                FROM equipment e
                JOIN maintenance_requests mr ON mr.equipment_id = e.id
                GROUP BY e.id, e.name, e.serial_number, e.category
                ORDER BY request_count DESC, open_count DESC, e.name ASC
                LIMIT ?;
                """;
        List<EquipmentBreakdownStat> stats = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stats.add(new EquipmentBreakdownStat(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("serial_number"),
                            rs.getString("category"),
                            rs.getInt("request_count"),
                            rs.getInt("open_count")
                    ));
                }
            }
        }
        return stats;
    }

    public MaintenanceRecord insertRecord(MaintenanceRecord record) throws SQLException {
        String sql = """
                INSERT INTO maintenance_records (
                    request_id, technician_id, inspection_findings, fault_diagnosis,
                    action_taken, parts_used, requester_notes, completion_date, cost
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, record.getRequestId());
            if (record.getTechnicianId() != null) {
                ps.setInt(2, record.getTechnicianId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, safeTrim(record.getInspectionFindings()));
            ps.setString(4, safeTrim(record.getFaultDiagnosis()));
            ps.setString(5, record.getActionTaken().trim());
            ps.setString(6, safeTrim(record.getPartsUsed()));
            ps.setString(7, safeTrim(record.getRequesterNotes()));
            ps.setString(8, record.getCompletionDate().toString());
            ps.setDouble(9, record.getCost());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    record.setId(keys.getInt(1));
                }
            }
            return record;
        }
    }

    public List<MaintenanceRecord> findRecordsByRequestId(int requestId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.request_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, requestId));
    }

    public List<MaintenanceRecord> findRecordsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE mr.equipment_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, equipmentId));
    }

    public List<MaintenanceRecord> findAllRecords() throws SQLException {
        String sql = BASE_RECORD_SELECT + " ORDER BY r.id DESC;";
        return queryRecords(sql, null);
    }

    public List<MaintenanceRecord> findRecordsByTechnician(int technicianId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.technician_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, technicianId));
    }

    public double sumTotalRepairCost() throws SQLException {
        String sql = "SELECT COALESCE(SUM(cost), 0.0) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    public int countAllRecords() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public record EquipmentBreakdownStat(int equipmentId, String equipmentName, String serialNumber,
                                         String category, int totalRequests, int openRequests) {
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<MaintenanceRequest> queryRequests(String sql, StatementBinder binder) throws SQLException {
        List<MaintenanceRequest> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRequestRow(rs));
                }
            }
        }
        return list;
    }

    private List<MaintenanceRecord> queryRecords(String sql, StatementBinder binder) throws SQLException {
        List<MaintenanceRecord> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecordRow(rs));
                }
            }
        }
        return list;
    }

    private void bindRequestParams(PreparedStatement ps, MaintenanceRequest request) throws SQLException {
        ps.setInt(1, request.getEquipmentId());
        ps.setString(2, safeTrim(request.getFaultTitle()));
        ps.setString(3, request.getProblemDescription().trim());
        ps.setString(4, safeTrim(request.getLocation()));
        ps.setString(5, request.getPriority().trim());
        ps.setString(6, request.getRequestDate().toString());
        setNullableDate(ps, 7, request.getDueDate());
        setNullableDate(ps, 8, request.getAssignedDate());
        setNullableDate(ps, 9, request.getStartedDate());
        setNullableDate(ps, 10, request.getResolvedDate());
        ps.setString(11, safeTrim(request.getUpdatedAt()));
        if (request.getTechnicianId() != null) {
            ps.setInt(12, request.getTechnicianId());
        } else {
            ps.setNull(12, Types.INTEGER);
        }
        if (request.getSubmittedByUserId() != null) {
            ps.setInt(13, request.getSubmittedByUserId());
        } else {
            ps.setNull(13, Types.INTEGER);
        }
        ps.setString(14, request.getStatus().trim());
        ps.setString(15, safeTrim(request.getResolutionSummary()));
    }

    private void setNullableDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date != null) {
            ps.setString(index, date.toString());
        } else {
            ps.setNull(index, Types.VARCHAR);
        }
    }

    private String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    private LocalDate parseDate(String dateText) {
        return (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;
    }

    private MaintenanceRequest mapRequestRow(ResultSet rs) throws SQLException {
        int rawTechId = rs.getInt("technician_id");
        Integer techId = rs.wasNull() ? null : rawTechId;
        int rawSubId = rs.getInt("submitted_by_user_id");
        Integer submittedByUserId = rs.wasNull() ? null : rawSubId;

        MaintenanceRequest req = new MaintenanceRequest(
                rs.getInt("id"),
                rs.getInt("equipment_id"),
                rs.getString("equipment_name"),
                rs.getString("problem_description"),
                rs.getString("priority"),
                parseDate(rs.getString("request_date")),
                techId,
                rs.getString("technician_name"),
                submittedByUserId,
                rs.getString("submitted_by_name"),
                rs.getString("status")
        );
        req.setFaultTitle(rs.getString("fault_title"));
        req.setLocation(rs.getString("location"));
        req.setDueDate(parseDate(rs.getString("due_date")));
        req.setAssignedDate(parseDate(rs.getString("assigned_date")));
        req.setStartedDate(parseDate(rs.getString("started_date")));
        req.setResolvedDate(parseDate(rs.getString("resolved_date")));
        req.setUpdatedAt(rs.getString("updated_at"));
        req.setResolutionSummary(rs.getString("resolution_summary"));
        return req;
    }

    private MaintenanceRecord mapRecordRow(ResultSet rs) throws SQLException {
        int rawTechId = rs.getInt("technician_id");
        Integer techId = rs.wasNull() ? null : rawTechId;

        MaintenanceRecord record = new MaintenanceRecord(
                rs.getInt("id"),
                rs.getInt("request_id"),
                rs.getString("equipment_name"),
                techId,
                rs.getString("technician_name"),
                rs.getString("action_taken"),
                parseDate(rs.getString("completion_date")),
                rs.getDouble("cost")
        );
        record.setInspectionFindings(rs.getString("inspection_findings"));
        record.setFaultDiagnosis(rs.getString("fault_diagnosis"));
        record.setPartsUsed(rs.getString("parts_used"));
        record.setRequesterNotes(rs.getString("requester_notes"));
        return record;
    }
}
