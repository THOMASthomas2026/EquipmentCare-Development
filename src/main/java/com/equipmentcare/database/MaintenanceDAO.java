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
 *
 * <p>A <strong>request</strong> reports a problem with an equipment item. A
 * <strong>repair record</strong> describes work that was done for a request, and one request can
 * have many records.</p>
 *
 * <p>Each public method opens its own connection with {@link Database#getConnection()} and closes
 * it before it returns, so two method calls never share a transaction. Lists of requests and
 * records are ordered newest first.</p>
 *
 * <p>This class does not check whether the values are valid or whether the user is allowed to make
 * the change. The caller must do this first.</p>
 */
public class MaintenanceDAO {

    /** Format of the time when a request was last updated, for example "2026-01-31 14:05". */
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Shared start of every query that reads requests. It adds the names of the equipment, technician
     * and submitter. If a request has no location, the location of its equipment is used.
     */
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

    /**
     * Shared start of every query that reads repair records. It adds the names of the equipment and
     * technician.
     */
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

    /**
     * Saves a new maintenance request and stores the generated ID in the given object.
     *
     * <p>If the request has no last update time, it is set to now.</p>
     *
     * @param request the request to save; its current ID is ignored
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Saves all the values of an existing request. The request is found by its ID.
     *
     * <p>The last update time of the given object is set to now.</p>
     *
     * @param request the request with its ID and new values
     * @return {@code true} if the request was updated; {@code false} if no request has this ID
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Changes the status of a request, together with its dates and resolution summary.
     *
     * <p>Values that are not given are kept as they are, so this method cannot remove a date or a
     * summary that was saved before. The last update time is set to now.</p>
     *
     * @param requestId the ID of the request
     * @param status the new status; must not be {@code null}
     * @param startedDate the new started date, or {@code null} to keep the current one
     * @param resolvedDate the new resolved date, or {@code null} to keep the current one
     * @param resolutionSummary the new summary; {@code null} or blank keeps the current one
     * @return {@code true} if the request was updated; {@code false} if no request has this ID
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Changes the status of a request and sets the matching date.
     *
     * <p>"In Progress" sets the started date to today, and "Resolved" sets the resolved date to today,
     * even if the request already has that date. Other statuses do not change the dates.</p>
     *
     * @param requestId the ID of the request
     * @param status the new status; must not be {@code null}
     * @return {@code true} if the request was updated; {@code false} if no request has this ID
     * @throws SQLException if a database error occurs
     */
    public boolean updateRequestStatusOnly(int requestId, String status) throws SQLException {
        LocalDate started = "In Progress".equalsIgnoreCase(status) ? LocalDate.now() : null;
        LocalDate resolved = "Resolved".equalsIgnoreCase(status) ? LocalDate.now() : null;
        return updateRequestStatusAndTimestamps(requestId, status, started, resolved, "");
    }

    /**
     * Deletes a maintenance request. The database also deletes its repair records.
     *
     * @param id the ID of the request to delete
     * @return {@code true} if the request was deleted; {@code false} if no request has this ID
     * @throws SQLException if a database error occurs
     */
    public boolean deleteRequest(int id) throws SQLException {
        String sql = "DELETE FROM maintenance_requests WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Finds a maintenance request by its ID.
     *
     * @param id the ID to look for
     * @return the matching request, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Gets all maintenance requests.
     *
     * @return the requests, or an empty list if there are none
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRequest> findAllRequests() throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC;";
        return queryRequests(sql, null);
    }

    /**
     * Finds the requests that have a given status.
     *
     * @param status the exact status to match; unlike in other methods, "All" has no special meaning
     * @return the matching requests
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRequest> findRequestsByStatus(String status) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.status = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setString(1, status));
    }

    /**
     * Finds the requests of an equipment item.
     *
     * @param equipmentId the ID of the equipment
     * @return the matching requests
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRequest> findRequestsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.equipment_id = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Finds the requests that are assigned to a technician.
     *
     * @param technicianId the ID of the technician
     * @param status the exact status to match; {@code null}, blank or "All" matches every status
     * @return the matching requests
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Finds the requests that a user submitted.
     *
     * @param userId the ID of the user
     * @param status the exact status to match; {@code null}, blank or "All" matches every status
     * @return the matching requests
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Gets the newest maintenance requests.
     *
     * @param limit the highest number of requests to return
     * @return the newest requests
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRequest> findRecentRequests(int limit) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC LIMIT ?;";
        return queryRequests(sql, ps -> ps.setInt(1, limit));
    }

    /**
     * Counts all maintenance requests.
     *
     * @return the number of requests
     * @throws SQLException if a database error occurs
     */
    public int countAllRequests() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Counts the requests that have a given status.
     *
     * @param status the exact status to match
     * @return the number of matching requests
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Counts the requests that have a given priority.
     *
     * @param priority the exact priority to match
     * @return the number of matching requests
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Counts the requests for each status. A status that no request has is not included.
     *
     * @return the number of requests for each status, ordered from the highest count to the lowest
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Finds the equipment with the most maintenance requests.
     *
     * <p>Equipment without requests is not included. Items with the same number of requests are ordered
     * by their open requests and then by name.</p>
     *
     * @param limit the highest number of equipment items to return
     * @return the statistics, ordered from the most requests to the fewest
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Saves a new repair record and stores the generated ID in the given object.
     *
     * <p>This does not change the status of the request.</p>
     *
     * @param record the record to save; its current ID is ignored and its completion date must not be
     *         {@code null}
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs, for example because the request does not exist
     */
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

    /**
     * Finds the repair records of a maintenance request.
     *
     * @param requestId the ID of the request
     * @return the matching records
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRecord> findRecordsByRequestId(int requestId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.request_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, requestId));
    }

    /**
     * Finds the repair records of an equipment item, from all of its requests.
     *
     * @param equipmentId the ID of the equipment
     * @return the matching records
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRecord> findRecordsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE mr.equipment_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Gets all repair records.
     *
     * @return the records, or an empty list if there are none
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRecord> findAllRecords() throws SQLException {
        String sql = BASE_RECORD_SELECT + " ORDER BY r.id DESC;";
        return queryRecords(sql, null);
    }

    /**
     * Finds the repair records that belong to a technician.
     *
     * @param technicianId the ID of the technician
     * @return the matching records
     * @throws SQLException if a database error occurs
     */
    public List<MaintenanceRecord> findRecordsByTechnician(int technicianId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.technician_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, technicianId));
    }

    /**
     * Adds up the cost of all repair records. Preventive maintenance costs are not included.
     *
     * @return the total cost, or {@code 0.0} if there are no records
     * @throws SQLException if a database error occurs
     */
    public double sumTotalRepairCost() throws SQLException {
        String sql = "SELECT COALESCE(SUM(cost), 0.0) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    /**
     * Counts all repair records.
     *
     * @return the number of records
     * @throws SQLException if a database error occurs
     */
    public int countAllRecords() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * The number of maintenance requests of one equipment item.
     *
     * @param equipmentId the ID of the equipment
     * @param equipmentName the name of the equipment
     * @param serialNumber the serial number of the equipment
     * @param category the category of the equipment
     * @param totalRequests the number of all its requests
     * @param openRequests the number of its requests that are Pending, Assigned or In Progress
     */
    public record EquipmentBreakdownStat(int equipmentId, String equipmentName, String serialNumber,
                                         String category, int totalRequests, int openRequests) {
    }

    /**
     * Sets the parameters of a query before it is run.
     */
    @FunctionalInterface
    private interface StatementBinder {
        /**
         * Sets the parameters of the statement.
         *
         * @param ps the statement to fill in
         * @throws SQLException if a parameter cannot be set
         */
        void bind(PreparedStatement ps) throws SQLException;
    }

    /**
     * Runs a query and converts every row to a maintenance request.
     *
     * @param sql the query to run
     * @param binder sets the parameters of the query, or {@code null} if it has none
     * @return the requests in the order of the query
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Runs a query and converts every row to a repair record.
     *
     * @param sql the query to run
     * @param binder sets the parameters of the query, or {@code null} if it has none
     * @return the records in the order of the query
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Fills in parameters 1 to 15 of an insert or update statement.
     *
     * <p>The order must match the columns in {@link #insertRequest(MaintenanceRequest)} and
     * {@link #updateRequest(MaintenanceRequest)}.</p>
     *
     * @param ps the statement to fill in
     * @param request the request that provides the values; its request date must not be {@code null}
     * @throws SQLException if a parameter cannot be set
     */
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

    /**
     * Sets a date parameter as text, or as {@code NULL} if there is no date.
     *
     * @param ps the statement to fill in
     * @param index the position of the parameter, starting at 1
     * @param date the date to set; may be {@code null}
     * @throws SQLException if the parameter cannot be set
     */
    private void setNullableDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date != null) {
            ps.setString(index, date.toString());
        } else {
            ps.setNull(index, Types.VARCHAR);
        }
    }

    /**
     * Removes the spaces around a text.
     *
     * @param text the text to trim; may be {@code null}
     * @return the trimmed text, or an empty string if the text is {@code null}
     */
    private String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    /**
     * Converts a stored text to a date.
     *
     * @param dateText the text in the format {@code yyyy-MM-dd}; may be {@code null} or blank
     * @return the date, or {@code null} if the text is {@code null} or blank
     * @throws java.time.format.DateTimeParseException if the text is not a valid date
     */
    private LocalDate parseDate(String dateText) {
        return (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;
    }

    /**
     * Creates a maintenance request from the current row of a result.
     *
     * @param rs the result of a {@link #BASE_REQUEST_SELECT} query, already placed on the row to read
     * @return a new request with the values of the row
     * @throws SQLException if a column cannot be read
     * @throws java.time.format.DateTimeParseException if a stored date is not valid
     */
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

    /**
     * Creates a repair record from the current row of a result.
     *
     * @param rs the result of a {@link #BASE_RECORD_SELECT} query, already placed on the row to read
     * @return a new record with the values of the row
     * @throws SQLException if a column cannot be read
     * @throws java.time.format.DateTimeParseException if a stored date is not valid
     */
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
