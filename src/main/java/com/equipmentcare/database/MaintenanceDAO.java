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
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Saves and finds maintenance requests and repair records, and works out figures about them.
 *
 * <p>A <strong>request</strong> says that a piece of equipment has a problem. A <strong>repair
 * record</strong> says what work was done for a request. One request can have several records.</p>
 *
 * <p>Every method opens its own connection and closes it when it is done, so two method calls are
 * saved separately. Lists show the newest first.</p>
 *
 * <p>These methods do not check that the values make sense or that the user is allowed to make the
 * change. Do that before calling them.</p>
 */
public class MaintenanceDAO {

    /** Records problems found in the saved data. */
    private static final Logger LOGGER = Logger.getLogger(MaintenanceDAO.class.getName());

    /**
     * How the "last updated" time is written, for example 2026-01-31 14:05.
     */
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * The first part of every search for requests. It also fetches the names of the equipment, technician
     * and sender. A request with no location of its own shows the equipment's location.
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
     * The first part of every search for repair records. It also fetches the names of the equipment and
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
     * Saves a new request and gives it an ID number.
     *
     * <p>A request that is still open (Pending, Assigned or In Progress) is saved without a resolved
     * date.</p>
     *
     * @param request the request to save; any ID it already has is ignored
     * @return the same object, now with its new ID
     * @throws SQLException if it cannot be saved
     */
    public MaintenanceRequest insertRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                INSERT INTO maintenance_requests
                    (equipment_id, fault_title, problem_description, location, priority, request_date,
                     due_date, assigned_date, started_date, resolved_date, updated_at,
                     technician_id, submitted_by_user_id, status, resolution_summary)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;

        if (isOpenStatus(request.getStatus())) {
            request.setResolvedDate(null);
        }
        if (request.getUpdatedAt() == null || request.getUpdatedAt().isBlank()) {
            request.setUpdatedAt(LocalDateTime.now().format(TS_FMT));
        }

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindRequestParams(ps, request);
            ps.executeUpdate();

            request.setId(lastInsertId(conn));
            return request;
        }
    }

    /**
     * Saves changes to a request. The "last updated" time is set to now.
     *
     * <ul>
     *   <li>A request that is open again (Pending, Assigned or In Progress) loses its resolved date.</li>
     *   <li>If a request has no location of its own and you did not change the one shown, it keeps
     *       following the equipment's location.</li>
     *   <li>A saved date that cannot be read is kept unless you give a new one.</li>
     * </ul>
     *
     * @param request the request, with its ID and new values
     * @return {@code true} if it was saved; {@code false} if no request has this ID
     * @throws SQLException if it cannot be saved
     */
    public boolean updateRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                UPDATE maintenance_requests
                SET equipment_id = ?1, fault_title = ?2, problem_description = ?3,
                    location = CASE WHEN COALESCE(location, '') = ''
                                     AND ?4 = (SELECT e.location FROM equipment e
                                               WHERE e.id = maintenance_requests.equipment_id)
                                    THEN '' ELSE ?4 END,
                    priority = ?5,
                    request_date = COALESCE(?6, request_date),
                    due_date = CASE WHEN ?7 IS NULL AND date(due_date) IS NOT due_date
                                    THEN due_date ELSE ?7 END,
                    assigned_date = CASE WHEN ?8 IS NULL AND date(assigned_date) IS NOT assigned_date
                                         THEN assigned_date ELSE ?8 END,
                    started_date = CASE WHEN ?9 IS NULL AND date(started_date) IS NOT started_date
                                        THEN started_date ELSE ?9 END,
                    resolved_date = CASE WHEN LOWER(?14) IN ('pending', 'assigned', 'in progress') THEN NULL
                                         WHEN ?10 IS NULL AND date(resolved_date) IS NOT resolved_date
                                         THEN resolved_date ELSE ?10 END,
                    updated_at = ?11, technician_id = ?12, submitted_by_user_id = ?13,
                    status = ?14, resolution_summary = ?15
                WHERE id = ?16;
                """;

        request.setUpdatedAt(LocalDateTime.now().format(TS_FMT));
        if (isOpenStatus(request.getStatus())) {
            request.setResolvedDate(null);
        }

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindRequestParams(ps, request);
            ps.setInt(16, request.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Changes the status of a request, and can add dates and a note on how it was solved.
     *
     * <ul>
     *   <li>The first started date and resolved date are kept. To correct one, use
     *       {@link #updateRequest(MaintenanceRequest)}.</li>
     *   <li>Opening a request again (Pending, Assigned or In Progress) removes its resolved date.</li>
     *   <li>An empty note keeps the old one.</li>
     * </ul>
     *
     * @param requestId the ID of the request
     * @param status the new status; cannot be {@code null}
     * @param startedDate the day work started, or {@code null}
     * @param resolvedDate the day the problem was solved, or {@code null}
     * @param resolutionSummary how it was solved, or {@code null}
     * @return {@code true} if it was saved; {@code false} if no request has this ID
     * @throws SQLException if it cannot be saved
     */
    public boolean updateRequestStatusAndTimestamps(int requestId, String status, LocalDate startedDate,
                                                    LocalDate resolvedDate, String resolutionSummary) throws SQLException {
        String sql = """
                UPDATE maintenance_requests
                SET status = ?1,
                    started_date = CASE WHEN date(started_date) = started_date THEN started_date
                                        ELSE COALESCE(?2, started_date) END,
                    resolved_date = CASE WHEN LOWER(?1) IN ('pending', 'assigned', 'in progress') THEN NULL
                                         WHEN date(resolved_date) = resolved_date THEN resolved_date
                                         ELSE COALESCE(?3, resolved_date) END,
                    resolution_summary = CASE WHEN ?4 <> '' THEN ?4 ELSE resolution_summary END,
                    updated_at = ?5
                WHERE id = ?6;
                """;
        String summary = resolutionSummary == null ? "" : resolutionSummary.trim();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim());
            setNullableDate(ps, 2, startedDate);
            setNullableDate(ps, 3, resolvedDate);
            ps.setString(4, summary);
            ps.setString(5, LocalDateTime.now().format(TS_FMT));
            ps.setInt(6, requestId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Changes the status of a request and fills in today's date where it fits: the started date for "In
     * Progress" and the resolved date for "Resolved". A date that is already saved is not replaced.
     *
     * @param requestId the ID of the request
     * @param status the new status; cannot be {@code null}
     * @return {@code true} if it was saved; {@code false} if no request has this ID
     * @throws SQLException if it cannot be saved
     */
    public boolean updateRequestStatusOnly(int requestId, String status) throws SQLException {
        LocalDate started = "In Progress".equalsIgnoreCase(status) ? LocalDate.now() : null;
        LocalDate resolved = "Resolved".equalsIgnoreCase(status) ? LocalDate.now() : null;
        return updateRequestStatusAndTimestamps(requestId, status, started, resolved, "");
    }

    /**
     * Deletes a request. <strong>Its repair records are deleted too.</strong>
     *
     * @param id the ID of the request
     * @return {@code true} if it was deleted; {@code false} if no request has this ID
     * @throws SQLException if it cannot be deleted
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
     * Finds one request by its ID.
     *
     * @param id the ID to look for
     * @return the request, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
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
     * Gets all requests.
     *
     * @return the requests, which is an empty list if there are none
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRequest> findAllRequests() throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC;";
        return queryRequests(sql, null);
    }

    /**
     * Gets the requests with a certain status.
     *
     * @param status the status, written exactly as saved; "All" does not work here
     * @return the matching requests
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRequest> findRequestsByStatus(String status) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.status = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setString(1, status));
    }

    /**
     * Gets the requests made for one piece of equipment.
     *
     * @param equipmentId the ID of the equipment
     * @return the matching requests
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRequest> findRequestsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.equipment_id = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Gets the requests given to a technician.
     *
     * @param technicianId the ID of the technician
     * @param status the status wanted; leave empty or use "All" for every status
     * @return the matching requests
     * @throws SQLException if the database cannot be read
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
     * Gets the requests sent in by a user.
     *
     * @param userId the ID of the user
     * @param status the status wanted; leave empty or use "All" for every status
     * @return the matching requests
     * @throws SQLException if the database cannot be read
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
     * Gets the newest requests.
     *
     * @param limit the most requests to return; zero or less returns none
     * @return the newest requests
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRequest> findRecentRequests(int limit) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC LIMIT ?;";
        return queryRequests(sql, ps -> ps.setInt(1, Math.max(0, limit)));
    }

    /**
     * Counts all requests.
     *
     * @return the number of requests
     * @throws SQLException if the database cannot be read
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
     * Counts the requests with a certain status.
     *
     * @param status the status, written exactly as saved
     * @return the number of requests
     * @throws SQLException if the database cannot be read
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
     * Counts the requests with a certain priority.
     *
     * @param priority the priority, written exactly as saved
     * @return the number of requests
     * @throws SQLException if the database cannot be read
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
     * Counts the requests for each status. A status with no requests is left out.
     *
     * @return each status with its number of requests, largest number first
     * @throws SQLException if the database cannot be read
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
     * Finds the equipment that has had the most requests. Equipment with none is left out.
     *
     * @param limit the most items to return; zero or less returns none
     * @return the figures, most requests first, then most open requests, then by name
     * @throws SQLException if the database cannot be read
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
            ps.setInt(1, Math.max(0, limit));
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
     * Saves a new repair record and gives it an ID number. The status of the request does not change.
     *
     * @param record the record to save; it needs a description of the work done and a completion date
     * @return the same object, now with its new ID
     * @throws SQLException if it cannot be saved, for example because the request does not exist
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
             PreparedStatement ps = conn.prepareStatement(sql)) {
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

            record.setId(lastInsertId(conn));
            return record;
        }
    }

    /**
     * Gets the repair records of one request.
     *
     * @param requestId the ID of the request
     * @return the matching records
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRecord> findRecordsByRequestId(int requestId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.request_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, requestId));
    }

    /**
     * Gets the whole repair history of one piece of equipment.
     *
     * @param equipmentId the ID of the equipment
     * @return the matching records
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRecord> findRecordsByEquipmentId(int equipmentId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE mr.equipment_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, equipmentId));
    }

    /**
     * Gets all repair records.
     *
     * @return the records, which is an empty list if there are none
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRecord> findAllRecords() throws SQLException {
        String sql = BASE_RECORD_SELECT + " ORDER BY r.id DESC;";
        return queryRecords(sql, null);
    }

    /**
     * Gets the repair records of one technician.
     *
     * @param technicianId the ID of the technician
     * @return the matching records
     * @throws SQLException if the database cannot be read
     */
    public List<MaintenanceRecord> findRecordsByTechnician(int technicianId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.technician_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, technicianId));
    }

    /**
     * Adds up the cost of all repairs. Planned (preventive) maintenance is not counted.
     *
     * @return the total cost, or zero if there are no records
     * @throws SQLException if the database cannot be read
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
     * @throws SQLException if the database cannot be read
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
     * How many requests one piece of equipment has had.
     *
     * @param equipmentId the ID of the equipment
     * @param equipmentName its name
     * @param serialNumber its serial number
     * @param category its category
     * @param totalRequests all its requests
     * @param openRequests those that are Pending, Assigned or In Progress
     */
    public record EquipmentBreakdownStat(int equipmentId, String equipmentName, String serialNumber,
                                         String category, int totalRequests, int openRequests) {
    }

    /** Fills in the values of a search before it runs. */
    @FunctionalInterface
    private interface StatementBinder {
        /**
         * Fills in the values.
         *
         * @param ps the search command
         * @throws SQLException if a value cannot be set
         */
        void bind(PreparedStatement ps) throws SQLException;
    }

    /**
     * Runs a search and returns the requests found.
     *
     * @param sql the search
     * @param binder fills in the values, or {@code null} if there are none
     * @return the requests
     * @throws SQLException if the database cannot be read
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
     * Runs a search and returns the repair records found.
     *
     * @param sql the search
     * @param binder fills in the values, or {@code null} if there are none
     * @return the records
     * @throws SQLException if the database cannot be read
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
     * Puts a request's values into a save command, in positions 1 to 15.
     *
     * @param ps the command to fill in
     * @param request the request being saved
     * @throws SQLException if a value cannot be set
     */
    private void bindRequestParams(PreparedStatement ps, MaintenanceRequest request) throws SQLException {
        ps.setInt(1, request.getEquipmentId());
        ps.setString(2, safeTrim(request.getFaultTitle()));
        ps.setString(3, request.getProblemDescription().trim());
        ps.setString(4, safeTrim(request.getLocation()));
        ps.setString(5, request.getPriority().trim());
        setNullableDate(ps, 6, request.getRequestDate());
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
     * Puts a date into a command, or leaves the place empty if there is no date.
     *
     * @param ps the command to fill in
     * @param index the position, counting from 1
     * @param date the date; may be {@code null}
     * @throws SQLException if the value cannot be set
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
     * @param text the text; may be {@code null}
     * @return the trimmed text, or empty text if there was none
     */
    private String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    /**
     * Says whether a status means the work is not finished.
     *
     * @param status the status; may be {@code null}
     * @return {@code true} for Pending, Assigned or In Progress
     */
    private boolean isOpenStatus(String status) {
        if (status == null) {
            return false;
        }
        String value = status.trim();
        return "Pending".equalsIgnoreCase(value) || "Assigned".equalsIgnoreCase(value)
                || "In Progress".equalsIgnoreCase(value);
    }

    /**
     * Gets the ID of the row this connection has just added.
     *
     * @param conn the connection that added the row
     * @return the new ID
     * @throws SQLException if it cannot be read
     */
    private int lastInsertId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("The new record has no ID.");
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
     * Turns one row from the database into a request.
     *
     * @param rs the results, positioned on the row to read
     * @return the request
     * @throws SQLException if the row cannot be read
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
     * Turns one row from the database into a repair record.
     *
     * @param rs the results, positioned on the row to read
     * @return the record
     * @throws SQLException if the row cannot be read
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
