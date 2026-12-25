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
 *
 * <p>Usernames and email addresses are saved in lowercase, and searches for them ignore letter
 * case. The find methods return users with any status, so the caller must check
 * {@link User#isActive()} before a user is allowed to sign in.</p>
 *
 * <p>Each public method opens its own connection with {@link Database#getConnection()} and closes
 * it before it returns. This class does not hash passwords, and it does not check whether the
 * values are valid or whether the user is allowed to make the change. The caller must do this
 * first.</p>
 */
public class UserDAO {

    /** Shared start of every query that reads users. It adds the name of the linked technician. */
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

    /**
     * Saves a new user and stores the generated ID in the given object.
     *
     * @param user the user to save, with a password that is already hashed; its current ID is ignored
     * @return the same object, with its new ID
     * @throws SQLException if a database error occurs, for example because the username, email address,
     *         technician or provider account is already used by another user
     */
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

    /**
     * Saves all the values of an existing user. The user is found by its ID.
     *
     * <p>This also replaces the password hash, role and status, so the object must hold their current
     * values. To change only one value, use {@link #updateProfilePhoto(int, String)} or
     * {@link #updateStatus(int, String)}.</p>
     *
     * @param user the user with its ID and new values
     * @return {@code true} if the user was updated; {@code false} if no user has this ID
     * @throws SQLException if a database error occurs, for example because the username, email address,
     *         technician or provider account is already used by another user
     */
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

    /**
     * Changes only the profile photo path of a user. The photo file itself is not changed.
     *
     * @param userId the ID of the user
     * @param photoPath the new path; {@code null} or blank removes the photo from the profile
     * @return {@code true} if the user was updated; {@code false} if no user has this ID
     * @throws SQLException if a database error occurs
     */
    public boolean updateProfilePhoto(int userId, String photoPath) throws SQLException {
        String sql = "UPDATE users SET profile_photo_path = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, safeTrim(photoPath));
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Changes only the status of a user. Saved Remember-Me sessions are not revoked.
     *
     * @param userId the ID of the user
     * @param status {@link User#STATUS_ACTIVE} or {@link User#STATUS_DISABLED}, in any letter case
     * @return {@code true} if the user was updated; {@code false} if no user has this ID
     * @throws SQLException if a database error occurs, for example because the status is not allowed
     */
    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim().toUpperCase());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Finds a user by username.
     *
     * @param username the username to look for; must not be {@code null}
     * @return the matching user, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
    public User findByUsername(String username) throws SQLException {
        String sql = BASE_SELECT + " WHERE LOWER(u.username) = LOWER(?);";
        return querySingle(sql, username.trim());
    }

    /**
     * Finds a user by email address.
     *
     * @param email the email address to look for
     * @return the matching user, or {@code null} if there is none or the address is {@code null} or
     *         blank
     * @throws SQLException if a database error occurs
     */
    public User findByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE TRIM(COALESCE(u.email, '')) <> '' AND LOWER(u.email) = LOWER(?);";
        return querySingle(sql, email.trim());
    }

    /**
     * Finds a user whose username or email address matches a text.
     *
     * <p>If the text is the username of one user and the email address of another, only one of them is
     * returned, and which one is not defined.</p>
     *
     * @param identifier the username or email address to look for
     * @return a matching user, or {@code null} if there is none or the text is {@code null} or blank
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Finds the user that is linked to a Google account.
     *
     * @param subject the exact Google account identifier to look for
     * @return the matching user, or {@code null} if there is none or the identifier is {@code null}
     *         or blank
     * @throws SQLException if a database error occurs
     */
    public User findByGoogleSubject(String subject) throws SQLException {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.google_subject = ?;";
        return querySingle(sql, subject.trim());
    }

    /**
     * Finds the user that is linked to a GitHub account.
     *
     * @param githubId the exact GitHub account ID to look for
     * @return the matching user, or {@code null} if there is none or the ID is {@code null} or blank
     * @throws SQLException if a database error occurs
     */
    public User findByGithubId(String githubId) throws SQLException {
        if (githubId == null || githubId.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.github_id = ?;";
        return querySingle(sql, githubId.trim());
    }

    /**
     * Finds a user by its ID.
     *
     * @param id the ID to look for
     * @return the matching user, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Gets all users, including disabled ones.
     *
     * @return the users ordered by ID, or an empty list if there are none
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Checks whether a username is already used.
     *
     * @param username the username to look for; must not be {@code null}
     * @param excludeId the ID of a user to leave out of the check, such as the user being edited, or
     *         {@code null} to check all users
     * @return {@code true} if another user has the username; {@code false} otherwise
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Checks whether an email address is already used.
     *
     * @param email the email address to look for
     * @param excludeId the ID of a user to leave out of the check, such as the user being edited, or
     *         {@code null} to check all users
     * @return {@code true} if another user has the address; {@code false} otherwise, also if the
     *         address is {@code null} or blank
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Counts the users that have a given profile photo path.
     *
     * @param photoPath the exact path to look for
     * @param excludeUserId the ID of a user to leave out of the count, or {@code null} to count all users
     * @return the number of matching users, or {@code 0} if the path is {@code null} or blank
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Checks whether a technician profile is already linked to a user.
     *
     * @param technicianId the ID of the technician
     * @param excludeUserId the ID of a user to leave out of the check, such as the user being edited, or
     *         {@code null} to check all users
     * @return {@code true} if another user is linked to the technician; {@code false} otherwise
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Counts all users, including disabled ones.
     *
     * @return the number of users
     * @throws SQLException if a database error occurs
     */
    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Counts the users that have a given role, including disabled ones.
     *
     * @param role the role to match; must not be {@code null}
     * @return the number of matching users
     * @throws SQLException if a database error occurs
     */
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

    /**
     * Runs a query with one text parameter and converts the first row to a user.
     *
     * @param sql the query to run, with exactly one parameter
     * @param param the value of the parameter
     * @return the user in the first row, or {@code null} if there are no rows
     * @throws SQLException if a database error occurs
     */
    private User querySingle(String sql, String param) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * Prepares an email address for saving.
     *
     * @param email the email address; may be {@code null}
     * @return the address in lowercase without outer spaces, or an empty string if it is {@code null}
     */
    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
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
     * Creates a user from the current row of a result.
     *
     * @param rs the result of a {@link #BASE_SELECT} query, already placed on the row to read
     * @return a new user with the values of the row
     * @throws SQLException if a column cannot be read
     * @throws IllegalArgumentException if the stored role is not a known role
     */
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
