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
 */
public class EquipmentDAO {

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

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM equipment WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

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

    public List<Equipment> search(String query) throws SQLException {
        return searchFiltered(query, null, null, null, null);
    }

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

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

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

    private LocalDate parseDate(String dateText) {
        return (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;
    }
}


