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
 */
public class TechnicianDAO {

    private static final String BASE_SELECT = """
            SELECT t.id, t.full_name, t.specialization, t.phone_number, t.availability_status,
                   COALESCE(t.email, '') AS email, COALESCE(t.active, 1) AS active,
                   COALESCE(u.profile_photo_path, '') AS profile_photo_path,
                   (SELECT COUNT(*) FROM maintenance_requests mr
                    WHERE mr.technician_id = t.id AND mr.status IN ('Assigned', 'In Progress')) AS active_task_count
            FROM technicians t
            LEFT JOIN users u ON u.technician_id = t.id
            """;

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

    public boolean setActive(int id, boolean active) throws SQLException {
        String sql = "UPDATE technicians SET active = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM technicians WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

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

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM technicians;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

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

    private void bindParams(PreparedStatement ps, Technician technician) throws SQLException {
        ps.setString(1, technician.getFullName().trim());
        ps.setString(2, technician.getSpecialization().trim());
        ps.setString(3, technician.getPhoneNumber().trim());
        ps.setString(4, technician.getAvailabilityStatus().trim());
        ps.setString(5, technician.getEmail() == null ? "" : technician.getEmail().trim());
        ps.setInt(6, technician.isActive() ? 1 : 0);
    }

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
