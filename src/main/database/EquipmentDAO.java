package com.equipmentcare.database;

import com.equipmentcare.model.Models.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for CRUD, search, filtering, and reporting on the equipment table.
 *
 * <p>Each public method opens its own connection with {@link Database#getConnection()} and closes
 * it before it returns. Text values are trimmed before they are saved, and dates are stored as
 * ISO-8601 text (for example "2026-01-31").</p>
 *
 * <p>This class does not check whether the values are valid or whether the user is allowed to make
 * the change. The caller must do this first.</p>
 */
public class EquipmentDAO {

    /**
     * Saves a new equipment item and stores the generated ID in the given object.
     *
     * @param equipment the equipment to save; its current ID is ignored
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs, for example because the serial number is already
     *         used
     */
    public Equipment insert(Equipment equipment) throws SQLException {
        String sql = """
                INSERT INTO equipment (
                    name, category, serial_number, location, purchase_date, condition, status,
                    description, model, manufacturer, warranty_expiry, assigned_department,
                    maintenance_interval_days, last_maintenance_date, next_maintenance_date
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindEquipmentParams(ps, equipment);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    equipment.setId(keys.getInt(1));
                }
            }
            return equipment;
        }
    }

    /**
     * Saves the values of an existing equipment item. The item is found by its ID.
     *
     * @param equipment the equipment with its ID and new values
     * @return {@code true} if the item was updated; {@code false} if no item has this ID
     * @throws SQLException if a database error occurs, for example because the serial number is already
     *         used by another item
     */
    public boolean update(Equipment equipment) throws SQLException {
        String sql = """
                UPDATE equipment
                SET name = ?, category = ?, serial_number = ?, location = ?,
                    purchase_date = ?, condition = ?, status = ?,
                    description = ?, model = ?, manufacturer = ?, warranty_expiry = ?,
                    assigned_department = ?, maintenance_interval_days = ?,
                    last_maintenance_date = ?, next_maintenance_date = ?
                WHERE id = ?;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEquipmentParams(ps, equipment);
            ps.setInt(16, equipment.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes an equipment item.
     *
     * <p>The database also deletes everything linked to it: its maintenance requests, their repair
     * records, and its preventive maintenance logs.</p>
     *
     * @param id the ID of the equipment to delete
     * @return {@code true} if the item was deleted; {@code false} if no item has this ID
     * @throws SQLException if a database error occurs
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM equipment WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Finds an equipment item by its ID.
     *
     * @param id the ID to look for
     * @return the matching equipment, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
    public Equipment findById(int id) throws SQLException {
        String sql = "SELECT * FROM equipment WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    /**
     * Gets all equipment, newest first.
     *
     * @return the equipment, or an empty list if there is none
     * @throws SQLException if a database error occurs
     */
    public List<Equipment> findAll() throws SQLException {
        String sql = "SELECT * FROM equipment ORDER BY id DESC;";
        List<Equipment> list = new ArrayList<>();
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
     * Searches equipment by text only, without filters.
     *
     * @param query the text to search for; {@code null} or blank returns all equipment
     * @return the matching equipment, newest first
     * @throws SQLException if a database error occurs
     * @see #searchFiltered(String, String, String, String, String)
     */
    public List<Equipment> search(String query) throws SQLException {
        return searchFiltered(query, null, null, null, null);
    }

    /**
     * Searches equipment by text and filters. An item must match all the values that are given.
     *
     * <p>The search text can appear anywhere in the ID, name, serial number, location, model,
     * manufacturer or category, and letter case is ignored. The category, status and condition must
     * match exactly, while the location filter matches part of the location and ignores letter case.</p>
     *
     * <p>A value that is {@code null} or blank is not used. For the four filters, "All" is not used
     * either.</p>
     *
     * @param query the text to search for
     * @param category the category to match
     * @param status the status to match
     * @param condition the condition to match
     * @param location the text that the location must contain
     * @return the matching equipment, newest first
     * @throws SQLException if a database error occurs
     */
    public List<Equipment> searchFiltered(String query, String category, String status,
                                          String condition, String location) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM equipment WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            sql.append("""
                     AND (CAST(id AS TEXT) LIKE ? OR LOWER(name) LIKE ? OR LOWER(serial_number) LIKE ?
                          OR LOWER(location) LIKE ? OR LOWER(COALESCE(model, '')) LIKE ?
                          OR LOWER(COALESCE(manufacturer, '')) LIKE ? OR LOWER(category) LIKE ?)
                    """);
            for (int i = 0; i < 7; i++) {
                params.add(pattern);
            }
        }
        if (category != null && !category.isBlank() && !"All".equalsIgnoreCase(category)) {
            sql.append(" AND category = ?");
            params.add(category.trim());
        }
        if (status != null && !status.isBlank() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND status = ?");
            params.add(status.trim());
        }
        if (condition != null && !condition.isBlank() && !"All".equalsIgnoreCase(condition)) {
            sql.append(" AND condition = ?");
            params.add(condition.trim());
        }
        if (location != null && !location.isBlank() && !"All".equalsIgnoreCase(location)) {
            sql.append(" AND LOWER(location) LIKE ?");
            params.add("%" + location.trim().toLowerCase() + "%");
        }
        sql.append(" ORDER BY id DESC;");

        List<Equipment> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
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
     * Gets the equipment that has a next maintenance date or a maintenance interval.
     *
     * @return the equipment ordered by next maintenance date, earliest first; items without a date come
     *         last
     * @throws SQLException if a database error occurs
     */
    public List<Equipment> findWithPreventiveSchedule() throws SQLException {
        String sql = """
                SELECT * FROM equipment
                WHERE next_maintenance_date IS NOT NULL OR maintenance_interval_days IS NOT NULL
                ORDER BY CASE WHEN next_maintenance_date IS NULL THEN 1 ELSE 0 END,
                         next_maintenance_date ASC, id DESC;
                """;
        List<Equipment> list = new ArrayList<>();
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
     * Checks whether a serial number is already used. Letter case and outer spaces are ignored.
     *
     * @param serialNumber the serial number to look for; must not be {@code null}
     * @param excludeId the ID of an item to leave out of the check, such as the item being edited, or
     *         {@code null} to check all items
     * @return {@code true} if another item uses the serial number; {@code false} otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean existsBySerialNumber(String serialNumber, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM equipment WHERE LOWER(serial_number) = LOWER(?) LIMIT 1;"
                : "SELECT 1 FROM equipment WHERE LOWER(serial_number) = LOWER(?) AND id <> ? LIMIT 1;";

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, serialNumber.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Counts all equipment.
     *
     * @return the number of equipment items
     * @throws SQLException if a database error occurs
     */
    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Counts the equipment that has a given status.
     *
     * @param status the exact status to match (for example "Operational")
     * @return the number of matching items
     * @throws SQLException if a database error occurs
     */
    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment WHERE status = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Counts the maintenance requests of an equipment item, whatever their status.
     *
     * @param equipmentId the ID of the equipment
     * @return the number of requests
     * @throws SQLException if a database error occurs
     */
    public int countRequestsForEquipment(int equipmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE equipment_id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, equipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Counts the equipment for each value of a column.
     *
     * <p>The column name is placed directly in the SQL text, so only "category", "condition" and
     * "status" are accepted.</p>
     *
     * @param columnName the column to group by
     * @return the number of items for each value, ordered from the highest count to the lowest
     * @throws IllegalArgumentException if the column is not supported
     * @throws SQLException if a database error occurs
     */
    public Map<String, Integer> countGroupedByColumn(String columnName) throws SQLException {
        if (!List.of("category", "condition", "status").contains(columnName)) {
            throw new IllegalArgumentException("Unsupported grouping column: " + columnName);
        }
        String sql = "SELECT " + columnName + " AS grp, COUNT(*) AS cnt FROM equipment GROUP BY "
                + columnName + " ORDER BY cnt DESC, grp ASC;";
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("grp"), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    /**
     * Fills in parameters 1 to 15 of an insert or update statement.
     *
     * <p>The order must match the columns in {@link #insert(Equipment)} and
     * {@link #update(Equipment)}. A maintenance interval that is missing or not above zero is saved as
     * {@code NULL}.</p>
     *
     * @param ps the statement to fill in
     * @param equipment the equipment that provides the values
     * @throws SQLException if a parameter cannot be set
     */
    private void bindEquipmentParams(PreparedStatement ps, Equipment equipment) throws SQLException {
        ps.setString(1, equipment.getName().trim());
        ps.setString(2, equipment.getCategory().trim());
        ps.setString(3, equipment.getSerialNumber().trim());
        ps.setString(4, equipment.getLocation().trim());
        setNullableDate(ps, 5, equipment.getPurchaseDate());
        ps.setString(6, equipment.getCondition().trim());
        ps.setString(7, equipment.getStatus().trim());
        ps.setString(8, safeTrim(equipment.getDescription()));
        ps.setString(9, safeTrim(equipment.getModel()));
        ps.setString(10, safeTrim(equipment.getManufacturer()));
        setNullableDate(ps, 11, equipment.getWarrantyExpiry());
        ps.setString(12, safeTrim(equipment.getAssignedDepartment()));
        if (equipment.getMaintenanceIntervalDays() != null && equipment.getMaintenanceIntervalDays() > 0) {
            ps.setInt(13, equipment.getMaintenanceIntervalDays());
        } else {
            ps.setNull(13, Types.INTEGER);
        }
        setNullableDate(ps, 14, equipment.getLastMaintenanceDate());
        setNullableDate(ps, 15, equipment.getNextMaintenanceDate());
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
     * Creates an equipment object from the current row of a result.
     *
     * @param rs the result, already placed on the row to read
     * @return a new equipment object with the values of the row
     * @throws SQLException if a column cannot be read
     * @throws java.time.format.DateTimeParseException if a stored date is not valid
     */
    private Equipment mapRow(ResultSet rs) throws SQLException {
        Equipment eq = new Equipment(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("serial_number"),
                rs.getString("location"),
                parseDate(rs.getString("purchase_date")),
                rs.getString("condition"),
                rs.getString("status")
        );
        eq.setDescription(rs.getString("description"));
        eq.setModel(rs.getString("model"));
        eq.setManufacturer(rs.getString("manufacturer"));
        eq.setWarrantyExpiry(parseDate(rs.getString("warranty_expiry")));
        eq.setAssignedDepartment(rs.getString("assigned_department"));

        int rawInterval = rs.getInt("maintenance_interval_days");
        eq.setMaintenanceIntervalDays(rs.wasNull() ? null : rawInterval);
        eq.setLastMaintenanceDate(parseDate(rs.getString("last_maintenance_date")));
        eq.setNextMaintenanceDate(parseDate(rs.getString("next_maintenance_date")));
        return eq;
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
}
