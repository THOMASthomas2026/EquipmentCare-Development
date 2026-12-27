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
import java.util.Locale;

/**
 * Saves, finds and changes user accounts.
 *
 * <p>Usernames and email addresses are saved in small letters, so capital letters make no difference
 * when searching. The search methods also return disabled users, so check {@link User#isActive()}
 * before letting anyone sign in.</p>
 *
 * <p>Every method opens its own connection and closes it when it is done. This class never scrambles
 * (hashes) passwords, and does not check that the values make sense or that the change is allowed. Do
 * that before calling it.</p>
 */
public class UserDAO {

    /**
     * The first part of every search for users. It also fetches the technician's name.
     */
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
     * Saves a new user and gives them an ID number.
     *
     * @param user the user, with a password that is already hashed; any ID they have is ignored
     * @return the same object, now with its new ID
     * @throws SQLException if it cannot be saved, for example because the username or email address is
     *         already used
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
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, normalize(user.getUsername()));
            ps.setString(3, normalize(user.getEmail()));
            ps.setInt(4, user.isEmailVerified() ? 1 : 0);
            ps.setString(5, user.getPasswordHash());
            ps.setString(6, user.getRole().name());
            ps.setString(7, user.getStatus().trim().toUpperCase(Locale.ROOT));
            if (user.getTechnicianId() != null) {
                ps.setInt(8, user.getTechnicianId());
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.setString(9, safeTrim(user.getProfilePhotoPath()));
            ps.setString(10, safeTrim(user.getGoogleSubject()));
            ps.setString(11, safeTrim(user.getGithubId()));
            ps.executeUpdate();

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
                if (rs.next()) {
                    user.setId(rs.getInt(1));
                }
            }
            return user;
        }
    }

    /**
     * Saves changes to a user, including their role and status, so give the object their current values.
     *
     * <p>An empty password hash keeps the old password. Saving the user as disabled also cancels their
     * "Remember Me" sign-ins and password reset links.</p>
     *
     * @param user the user, with their ID and new values
     * @return {@code true} if it was saved; {@code false} if no user has this ID
     * @throws SQLException if it cannot be saved; nothing is changed
     */
    public boolean update(User user) throws SQLException {
        String sql = """
                UPDATE users
                SET full_name = ?1, username = ?2, email = ?3, email_verified = ?4,
                    password_hash = CASE WHEN ?5 IS NULL OR TRIM(?5) = '' THEN password_hash ELSE ?5 END,
                    role = ?6, status = ?7, technician_id = ?8, profile_photo_path = ?9,
                    google_subject = ?10, github_id = ?11
                WHERE id = ?12;
                """;
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName().trim());
                ps.setString(2, normalize(user.getUsername()));
                ps.setString(3, normalize(user.getEmail()));
                ps.setInt(4, user.isEmailVerified() ? 1 : 0);
                ps.setString(5, user.getPasswordHash());
                ps.setString(6, user.getRole().name());
                String status = user.getStatus().trim().toUpperCase(Locale.ROOT);
                ps.setString(7, status);
                if (user.getTechnicianId() != null) {
                    ps.setInt(8, user.getTechnicianId());
                } else {
                    ps.setNull(8, Types.INTEGER);
                }
                ps.setString(9, safeTrim(user.getProfilePhotoPath()));
                ps.setString(10, safeTrim(user.getGoogleSubject()));
                ps.setString(11, safeTrim(user.getGithubId()));
                ps.setInt(12, user.getId());
                boolean updated = ps.executeUpdate() > 0;
                if (User.STATUS_DISABLED.equals(status)) {
                    cancelSignInTokens(conn, user.getId());
                }
                conn.commit();
                return updated;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Changes only a user's profile photo. The picture file itself is not touched.
     *
     * @param userId the ID of the user
     * @param photoPath where the new photo is; empty removes the photo
     * @return {@code true} if it was saved; {@code false} if no user has this ID
     * @throws SQLException if it cannot be saved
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
     * Turns a user account on or off.
     *
     * <p>Disabling an account also cancels its "Remember Me" sign-ins and password reset links, so they
     * do not work again if the account is turned back on.</p>
     *
     * @param userId the ID of the user
     * @param status {@link User#STATUS_ACTIVE} or {@link User#STATUS_DISABLED}
     * @return {@code true} if it was saved; {@code false} if no user has this ID
     * @throws SQLException if it cannot be saved; nothing is changed
     */
    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE id = ?;";
        String newStatus = status.trim().toUpperCase(Locale.ROOT);
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newStatus);
                ps.setInt(2, userId);
                boolean updated = ps.executeUpdate() > 0;
                if (User.STATUS_DISABLED.equals(newStatus)) {
                    cancelSignInTokens(conn, userId);
                }
                conn.commit();
                return updated;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Finds a user by username.
     *
     * @param username the username
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public User findByUsername(String username) throws SQLException {
        String sql = BASE_SELECT + " WHERE LOWER(u.username) = LOWER(?);";
        return username == null ? null : querySingle(sql, normalize(username));
    }

    /**
     * Finds a user by email address.
     *
     * @param email the email address
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public User findByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE TRIM(COALESCE(u.email, '')) <> '' AND LOWER(u.email) = LOWER(?);";
        return querySingle(sql, normalize(email));
    }

    /**
     * Finds the user who typed a username or email address to sign in.
     *
     * <p>If the text matches two different users: for text containing "@", the user who has verified that
     * email address is chosen, then a username match. Otherwise the username match is chosen.</p>
     *
     * @param identifier a username or email address
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public User findByUsernameOrEmail(String identifier) throws SQLException {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        String value = normalize(identifier);
        // Text with "@" means an email address: a verified owner of it comes before a username.
        String order = value.contains("@")
                ? " ORDER BY CASE WHEN LOWER(u.email) = ?1 AND u.email_verified = 1 THEN 0"
                        + " WHEN LOWER(u.username) = ?1 THEN 1 ELSE 2 END, u.id LIMIT 1;"
                : " ORDER BY CASE WHEN LOWER(u.username) = ?1 THEN 0 ELSE 1 END, u.id LIMIT 1;";
        String sql = BASE_SELECT
                + " WHERE LOWER(u.username) = ?1"
                + " OR (TRIM(COALESCE(u.email, '')) <> '' AND LOWER(u.email) = ?1)"
                + order;
        return querySingle(sql, value);
    }

    /**
     * Finds the user connected to a Google account.
     *
     * @param subject Google's ID for the account
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public User findByGoogleSubject(String subject) throws SQLException {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.google_subject = ?;";
        return querySingle(sql, subject.trim());
    }

    /**
     * Finds the user connected to a GitHub account.
     *
     * @param githubId GitHub's ID for the account
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
     */
    public User findByGithubId(String githubId) throws SQLException {
        if (githubId == null || githubId.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + " WHERE u.github_id = ?;";
        return querySingle(sql, githubId.trim());
    }

    /**
     * Finds a user by their ID.
     *
     * @param id the ID to look for
     * @return the user, or {@code null} if there is none
     * @throws SQLException if the database cannot be read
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
     * @return the users in ID order, which is an empty list if there are none
     * @throws SQLException if the database cannot be read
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
     * Checks whether a username is already taken, either as someone's username or as their email address.
     *
     * @param username the username wanted
     * @param excludeId a user to ignore, usually the one being edited; {@code null} checks everyone
     * @return {@code true} if it is taken
     * @throws SQLException if the database cannot be read
     */
    public boolean existsByUsername(String username, Integer excludeId) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM users WHERE (LOWER(username) = ?1 OR LOWER(email) = ?1)"
                + (excludeId == null ? "" : " AND id <> ?2") + " LIMIT 1;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalize(username));
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Checks whether another user already has an email address.
     *
     * @param email the email address
     * @param excludeId a user to ignore, usually the one being edited; {@code null} checks everyone
     * @return {@code true} if it is taken; {@code false} if it is free or empty
     * @throws SQLException if the database cannot be read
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
            ps.setString(1, normalize(email));
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Counts how many users use the same photo file, for example before deleting the file.
     *
     * @param photoPath where the photo is, written exactly as saved
     * @param excludeUserId a user to leave out, or {@code null} to count everyone
     * @return the number of users
     * @throws SQLException if the database cannot be read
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
     * Checks whether a technician profile already belongs to a user account.
     *
     * @param technicianId the ID of the technician
     * @param excludeUserId a user to ignore, or {@code null} to check everyone
     * @return {@code true} if it is taken
     * @throws SQLException if the database cannot be read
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
     * @throws SQLException if the database cannot be read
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
     * Counts the users with a certain role, <strong>including disabled ones</strong>.
     *
     * @param role the role
     * @return the number of users
     * @throws SQLException if the database cannot be read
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
     * Runs a search that takes one value and returns the first user found.
     *
     * @param sql the search
     * @param param the value
     * @return the user, or {@code null} if nothing matches
     * @throws SQLException if the database cannot be read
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
     * Cancels a user's "Remember Me" sign-ins and password reset links.
     *
     * @param conn the connection to use
     * @param userId the ID of the user
     * @throws SQLException if it cannot be saved
     */
    private void cancelSignInTokens(Connection conn, int userId) throws SQLException {
        String[] statements = {
                "UPDATE remember_tokens SET revoked = 1 WHERE user_id = ?;",
                "UPDATE password_reset_tokens SET used = 1 WHERE user_id = ?;"
        };
        for (String sql : statements) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Removes outer spaces and changes the text to small letters.
     *
     * @param text the text; may be {@code null}
     * @return the changed text, or empty text if there was none
     */
    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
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
     * Turns one row from the database into a user.
     *
     * @param rs the results, positioned on the row to read
     * @return the user
     * @throws SQLException if the row cannot be read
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
