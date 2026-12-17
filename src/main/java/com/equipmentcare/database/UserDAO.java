package com.equipmentcare.database;

import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for user accounts, profile details, photos, and provider links.
 */
public class UserDAO {

    private static final String BASE_SELECT = """
            SELECT u.id, u.full_name, u.username,
                   COALESCE(u.email, '') AS email,
                   COALESCE(u.email_verified, 0) AS email_verified,
                   u.password_hash, u.role, u.status,
                   u.technician_id, t.full_name AS technician_name,
                   COALESCE(u.profile_photo_path, '') AS profile_photo_path,
                   COALESCE(u.google_subject, '') AS google_subject,
                   COALESCE(u.github_id, '') AS github_id
            FROM users u
            LEFT JOIN technicians t ON u.technician_id = t.id
            """;

    public User insert(User user) throws SQLException {
        String sql = """
                INSERT INTO users (
                    full_name, username, email, email_verified, password_hash, role, status,
                    technician_id, profile_photo_path, google_subject, github_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getUsername().trim().toLowerCase());
            ps.setString(3, normalizeEmail(user.getEmail()));
            ps.setInt(4, user.isEmailVerified() ? 1 : 0);
            ps.setString(5, user.getPasswordHash());
            ps.setString(6, user.getRole().name());
            ps.setString(7, user.getStatus().trim().toUpperCase());
            if (user.getTechnicianId() != null) {
                ps.setInt(8, user.getTechnicianId());
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.setString(9, safeTrim(user.getProfilePhotoPath()));
            ps.setString(10, safeTrim(user.getGoogleSubject()));
            ps.setString(11, safeTrim(user.getGithubId()));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getInt(1));
                }
            }
            return user;
        }
    }

    public boolean update(User user) throws SQLException {
        String sql = """
                UPDATE users
                SET full_name = ?, username = ?, email = ?, email_verified = ?, password_hash = ?,
                    role = ?, status = ?, technician_id = ?, profile_photo_path = ?,
                    google_subject = ?, github_id = ?
                WHERE id = ?;
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getUsername().trim().toLowerCase());
            ps.setString(3, normalizeEmail(user.getEmail()));
            ps.setInt(4, user.isEmailVerified() ? 1 : 0);
            ps.setString(5, user.getPasswordHash());
            ps.setString(6, user.getRole().name());
            ps.setString(7, user.getStatus().trim().toUpperCase());
            if (user.getTechnicianId() != null) {
                ps.setInt(8, user.getTechnicianId());
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.setString(9, safeTrim(user.getProfilePhotoPath()));
            ps.setString(10, safeTrim(user.getGoogleSubject()));
            ps.setString(11, safeTrim(user.getGithubId()));
            ps.setInt(12, user.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateProfilePhoto(int userId, String photoPath) throws SQLException {
        String sql = "UPDATE users SET profile_photo_path = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, safeTrim(photoPath));
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim().toUpperCase());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public User findByUsername(String username) throws SQLException {
        String sql = BASE_SELECT + " WHERE LOWER(u.username) = LOWER(?);";
        return querySingle(sql, username.trim());
    }

    public User findByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE TRIM(COALESCE(u.email, '')) <> '' AND LOWER(u.email) = LOWER(?);";
        return querySingle(sql, email.trim());
    }

    public User findByUsernameOrEmail(String identifier) throws SQLException {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        String trimmed = identifier.trim();
        String sql = BASE_SELECT + """
                 WHERE LOWER(u.username) = LOWER(?)
                    OR (TRIM(COALESCE(u.email, '')) <> '' AND LOWER(u.email) = LOWER(?));
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public User findByGoogleSubject(String subject) throws SQLException {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.google_subject = ?;";
        return querySingle(sql, subject.trim());
    }

    public User findByGithubId(String githubId) throws SQLException {
        if (githubId == null || githubId.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.github_id = ?;";
        return querySingle(sql, githubId.trim());
    }

    public User findById(int id) throws SQLException {
        String sql = BASE_SELECT + " WHERE u.id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY u.id ASC;";
        List<User> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public boolean existsByUsername(String username, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1;"
                : "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) AND id <> ? LIMIT 1;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByEmail(String email, Integer excludeId) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        String sql = excludeId == null
                ? "SELECT 1 FROM users WHERE TRIM(COALESCE(email, '')) <> '' AND LOWER(email) = LOWER(?) LIMIT 1;"
                : "SELECT 1 FROM users WHERE TRIM(COALESCE(email, '')) <> '' AND LOWER(email) = LOWER(?) AND id <> ? LIMIT 1;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countUsersWithPhotoPath(String photoPath, Integer excludeUserId) throws SQLException {
        if (photoPath == null || photoPath.isBlank()) {
            return 0;
        }
        String sql = excludeUserId == null
                ? "SELECT COUNT(*) FROM users WHERE profile_photo_path = ?;"
                : "SELECT COUNT(*) FROM users WHERE profile_photo_path = ? AND id <> ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, photoPath.trim());
            if (excludeUserId != null) {
                ps.setInt(2, excludeUserId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean isTechnicianLinkedToOtherUser(int technicianId, Integer excludeUserId) throws SQLException {
        String sql = excludeUserId == null
                ? "SELECT 1 FROM users WHERE technician_id = ? LIMIT 1;"
                : "SELECT 1 FROM users WHERE technician_id = ? AND id <> ? LIMIT 1;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, technicianId);
            if (excludeUserId != null) {
                ps.setInt(2, excludeUserId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countByRole(Role role) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private User querySingle(String sql, String param) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    private User mapRow(ResultSet rs) throws SQLException {
        int rawTechId = rs.getInt("technician_id");
        Integer techId = rs.wasNull() ? null : rawTechId;

        User user = new User(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("password_hash"),
                Role.fromString(rs.getString("role")),
                rs.getString("status"),
                techId,
                rs.getString("technician_name")
        );
        user.setEmail(rs.getString("email"));
        user.setEmailVerified(rs.getInt("email_verified") == 1);
        user.setProfilePhotoPath(rs.getString("profile_photo_path"));
        user.setGoogleSubject(rs.getString("google_subject"));
        user.setGithubId(rs.getString("github_id"));
        return user;
    }
}
