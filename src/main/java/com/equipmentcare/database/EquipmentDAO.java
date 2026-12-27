package com.equipmentcare.database;

import com.equipmentcare.model.Models.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Saves, finds, changes and deletes equipment in the database.
 *
 * <p>Every method opens its own connection and closes it when it is done. Spaces at the start and
 * end of text are removed before saving. Dates are saved as year-month-day, for example
 * 2026-01-31.</p>
 *
 * <p>These methods do not check that the values make sense or that the user is allowed to make the
 * change. Do that before calling them.</p>
 */
public class EquipmentDAO {

    /** Records problems found in the saved data. */
    private static final Logger LOGGER = Logger.getLogger(EquipmentDAO.class.getName());

    /**
     * Saves a new piece of equipment and gives it an ID number.
     *
     * @param equipment the equipment to save; any ID it already has is ignored
     * @return the same object, now with its new ID
     * @throws SQLException if it cannot be saved, for example because the serial number is already used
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
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEquipmentParams(ps, equipment);
            ps.executeUpdate();

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
                if (rs.next()) {
                    equipment.setId(rs.getInt(1));
                }
            }
            return equipment;
        }
    }

    /**
     * Saves changes to a piece of equipment.
     *
     * <p>If a saved date could not be read and you give no new date, the saved value is kept so that it
     * can still be corrected.</p>
     *
     * @param equipment the equipment, with its ID and new values
     * @return {@code true} if it was saved; {@code false} if no equipment has this ID
     * @throws SQLException if it cannot be saved, for example because other equipment has the same serial
     *         number
     */
    public boolean update(Equipment equipment) throws SQLException {
        String sql = """
                UPDATE equipment
                SET name = ?1, category = ?2, serial_number = ?3, location = ?4,
                    purchase_date = CASE WHEN ?5 IS NULL AND date(purchase_date) IS NOT purchase_date
                                         THEN purchase_date ELSE ?5 END,
                    condition = ?6, status = ?7, description = ?8, model = ?9, manufacturer = ?10,
                    warranty_expiry = CASE WHEN ?11 IS NULL AND date(warranty_expiry) IS NOT warranty_expiry
                                           THEN warranty_expiry ELSE ?11 END,
                    assigned_department = ?12, maintenance_interval_days = ?13,
                    last_maintenance_date = CASE WHEN ?14 IS NULL
                                                  AND date(last_maintenance_date) IS NOT last_maintenance_date
                                                 THEN last_maintenance_date ELSE ?14 END,
                    next_maintenance_date = CASE WHEN ?15 IS NULL
                                                  AND date(next_maintenance_date) IS NOT next_maintenance_date
                                                 THEN next_maintenance_date ELSE ?15 END
                WHERE id = ?16;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEquipmentParams(ps, equipment);
            ps.setInt(16, equipment.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a piece of equipment.
     *
     * <p><strong>This also deletes its history:</strong> its maintenance requests, repair records and
     * preventive maintenance records.</p>
     *
     * @param id the ID of the equipment
     * @return {@code true} if it was deleted; {@code false} if no equipment has this ID
     * @throws SQLException if it cannot be deleted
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
     * Finds one piece of equipment by its ID.
     *
     * @param id the ID to look for
     * @return the equipment, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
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
     * Gets all the equipment, newest first.
     *
     * @return a list of equipment, which is empty if there is none
     * @throws SQLException if the database cannot be read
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
     * Searches the equipment by text.
     *
     * @param query the text to look for; leave it empty to get everything
     * @return the matching equipment, newest first
     * @throws SQLException if the database cannot be read
     * @see #searchFiltered(String, String, String, String, String)
     */
    public List<Equipment> search(String query) throws SQLException {
        return searchFiltered(query, null, null, null, null);
    }

    /**
     * Searches the equipment by text and filters. Results must match everything you give.
     *
     * <p>The search text may be any part of the ID, name, serial number, location, model, manufacturer or
     * category. Characters such as {@code %} and {@code _} are searched for as written. Capital and small
     * English letters are treated the same.</p>
     *
     * <p>Category, status and condition must match completely. For location, part of the name is
     * enough.</p>
     *
     * <p>Leave a value empty ({@code null} or blank) to skip it. For the four filters, "All" also skips
     * it.</p>
     *
     * @param query the text to look for
     * @param category the category wanted
     * @param status the status wanted
     * @param condition the condition wanted
     * @param location all or part of the location wanted
     * @return the matching equipment, newest first
     * @throws SQLException if the database cannot be read
     */
    public List<Equipment> searchFiltered(String query, String category, String status,
                                          String condition, String location) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM equipment WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            String pattern = containsPattern(query);
            sql.append("""
                     AND (CAST(id AS TEXT) LIKE ? ESCAPE '!' OR name LIKE ? ESCAPE '!'
                          OR serial_number LIKE ? ESCAPE '!' OR location LIKE ? ESCAPE '!'
                          OR model LIKE ? ESCAPE '!' OR manufacturer LIKE ? ESCAPE '!'
                          OR category LIKE ? ESCAPE '!')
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
            sql.append(" AND location LIKE ? ESCAPE '!'");
            params.add(containsPattern(location));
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
     * Gets the equipment that has planned maintenance: a next maintenance date or a repeat interval.
     *
     * @return the equipment with the earliest date first; equipment without a date comes last
     * @throws SQLException if the database cannot be read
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
     * Checks whether a serial number is already taken. Capital letters and outer spaces make no
     * difference.
     *
     * @param serialNumber the serial number to check
     * @param excludeId equipment to ignore, usually the one being edited; {@code null} checks everything
     * @return {@code true} if it is taken; {@code false} if it is free or {@code serialNumber} is
     *         {@code null}
     * @throws SQLException if the database cannot be read
     */
    public boolean existsBySerialNumber(String serialNumber, Integer excludeId) throws SQLException {
        if (serialNumber == null) {
            return false;
        }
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
     * Counts all the equipment.
     *
     * @return the number of items
     * @throws SQLException if the database cannot be read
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
     * Counts the equipment with a certain status.
     *
     * @param status the status, written exactly as saved, for example "Operational"
     * @return the number of items
     * @throws SQLException if the database cannot be read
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
     * Counts all maintenance requests made for one piece of equipment, finished or not.
     *
     * @param equipmentId the ID of the equipment
     * @return the number of requests
     * @throws SQLException if the database cannot be read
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
     * Counts how many items there are of each category, condition or status.
     *
     * @param columnName {@code "category"}, {@code "condition"} or {@code "status"}
     * @return each value with its number of items, largest number first
     * @throws IllegalArgumentException if any other column is asked for
     * @throws SQLException if the database cannot be read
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
     * Builds the search pattern for "contains this text", so that {@code %} and {@code _} have no special
     * meaning.
     *
     * @param text the text to look for
     * @return the pattern to use with {@code LIKE ... ESCAPE '!'}
     */
    private String containsPattern(String text) {
        String literal = text.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + literal + "%";
    }

    /**
     * Puts the equipment's values into a save command, in positions 1 to 15.
     *
     * <p>A repeat interval that is missing or not above zero is left empty.</p>
     *
     * @param ps the command to fill in
     * @param equipment the equipment being saved
     * @throws SQLException if a value cannot be set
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
     * Turns one row from the database into an equipment object.
     *
     * @param rs the results, positioned on the row to read
     * @return the equipment
     * @throws SQLException if the row cannot be read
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
     * Reads a saved date. A damaged date is logged and treated as empty, so that one bad value does not
     * stop the whole list from loading.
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
}
