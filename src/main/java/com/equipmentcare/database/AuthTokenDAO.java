package com.equipmentcare.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Data Access Object for revocable Remember-Me session tokens and single-use password reset tokens.
 *
 * <p>This class reads and writes two tables:</p>
 * <ul>
 *   <li><strong>{@code remember_tokens}:</strong> Remember-Me sessions. Each one is found by its
 *       selector and stores a hash of its validator.</li>
 *   <li><strong>{@code password_reset_tokens}:</strong> password reset requests. Each one is found
 *       by the hash of its token.</li>
 * </ul>
 *
 * <p>This class only stores and returns data. It does not create or hash tokens, and its find
 * methods also return tokens that are expired, revoked or used. Callers must check these values
 * before they accept a token.</p>
 *
 * <p>Dates are stored as ISO-8601 text in the local time of the computer, without a time zone.</p>
 */
public class AuthTokenDAO {

    /**
     * A Remember-Me token as stored in the database.
     *
     * @param id            the unique ID of the token
     * @param userId        the ID of the user who owns the token
     * @param selector      the public part of the token, used to look it up
     * @param validatorHash the hash of the secret part of the token
     * @param expiresAt     the date and time when the token expires
     * @param revoked       {@code true} if the token has been revoked
     */
    public record RememberTokenRecord(int id, int userId, String selector, String validatorHash,
                                      LocalDateTime expiresAt, boolean revoked) {
    }

    /**
     * A password reset token as stored in the database.
     *
     * @param id        the unique ID of the token
     * @param userId    the ID of the user who owns the token
     * @param tokenHash the hash of the token
     * @param expiresAt the date and time when the token expires
     * @param used      {@code true} if the token has been used or invalidated
     */
    public record ResetTokenRecord(int id, int userId, String tokenHash, LocalDateTime expiresAt, boolean used) {
    }

    /**
     * Saves a new Remember-Me token that is not revoked. The creation time is set to now.
     *
     * @param userId        the ID of the user who owns the token
     * @param selector      the public part of the token, used to look it up
     * @param validatorHash the hash of the secret part of the token; never pass the plain value
     * @param expiresAt     the date and time when the token expires; must not be {@code null}
     * @throws SQLException if a database error occurs
     */
    public void insertRememberToken(int userId, String selector, String validatorHash, LocalDateTime expiresAt)
            throws SQLException {
        String sql = """
                INSERT INTO remember_tokens (user_id, selector, validator_hash, expires_at, created_at, revoked)
                VALUES (?, ?, ?, ?, ?, 0);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, selector);
            ps.setString(3, validatorHash);
            ps.setString(4, expiresAt.toString());
            ps.setString(5, LocalDateTime.now().toString());
            ps.executeUpdate();
        }
    }

    /**
     * Finds a Remember-Me token by its selector.
     *
     * <p>The result may be expired or revoked, so the caller must check both, and must also verify
     * the validator against the stored hash.</p>
     *
     * @param selector the selector to look for
     * @return the matching token, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
    public RememberTokenRecord findRememberTokenBySelector(String selector) throws SQLException {
        String sql = """
                SELECT id, user_id, selector, validator_hash, expires_at, revoked
                FROM remember_tokens
                WHERE selector = ?;
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, selector);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new RememberTokenRecord(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("selector"),
                        rs.getString("validator_hash"),
                        LocalDateTime.parse(rs.getString("expires_at")),
                        rs.getInt("revoked") == 1
                );
            }
        }
    }

    /**
     * Revokes one Remember-Me token. Does nothing if the selector does not exist.
     *
     * @param selector the selector of the token to revoke
     * @throws SQLException if a database error occurs
     */
    public void revokeRememberTokenBySelector(String selector) throws SQLException {
        String sql = "UPDATE remember_tokens SET revoked = 1 WHERE selector = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, selector);
            ps.executeUpdate();
        }
    }

    /**
     * Revokes every Remember-Me token of a user.
     *
     * @param userId the ID of the user
     * @throws SQLException if a database error occurs
     */
    public void revokeAllRememberTokensForUser(int userId) throws SQLException {
        String sql = "UPDATE remember_tokens SET revoked = 1 WHERE user_id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Marks every unused password reset token of a user as used, so that none of them can be used
     * again.
     *
     * @param userId the ID of the user
     * @throws SQLException if a database error occurs
     */
    public void invalidatePendingResetTokensForUser(int userId) throws SQLException {
        String sql = "UPDATE password_reset_tokens SET used = 1 WHERE user_id = ? AND used = 0;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Saves a new, unused password reset token. The creation time is set to now.
     *
     * <p>Older tokens of the user stay valid unless
     * {@link #invalidatePendingResetTokensForUser(int)} is called.</p>
     *
     * @param userId    the ID of the user who owns the token
     * @param tokenHash the hash of the token; never pass the plain value
     * @param expiresAt the date and time when the token expires; must not be {@code null}
     * @throws SQLException if a database error occurs
     */
    public void insertResetToken(int userId, String tokenHash, LocalDateTime expiresAt) throws SQLException {
        String sql = """
                INSERT INTO password_reset_tokens (user_id, token_hash, expires_at, used, created_at)
                VALUES (?, ?, ?, 0, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, tokenHash);
            ps.setString(3, expiresAt.toString());
            ps.setString(4, LocalDateTime.now().toString());
            ps.executeUpdate();
        }
    }

    /**
     * Finds the newest password reset token with the given hash.
     *
     * <p>The result may be expired or already used, so the caller must check both.</p>
     *
     * @param tokenHash the hash to look for
     * @return the matching token, or {@code null} if there is none
     * @throws SQLException if a database error occurs
     */
    public ResetTokenRecord findResetTokenByHash(String tokenHash) throws SQLException {
        String sql = """
                SELECT id, user_id, token_hash, expires_at, used
                FROM password_reset_tokens
                WHERE token_hash = ?
                ORDER BY id DESC LIMIT 1;
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new ResetTokenRecord(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("token_hash"),
                        LocalDateTime.parse(rs.getString("expires_at")),
                        rs.getInt("used") == 1
                );
            }
        }
    }

    /**
     * Atomically updates the user's password hash, marks the reset token as used,
     * and revokes all active Remember-Me sessions for the user.
     *
     * <p>All three changes run in one transaction, so either all of them are saved or none of them
     * are. If the token was already used, nothing is changed.</p>
     *
     * <p>This method does not check that the token has not expired or that it belongs to the given
     * user. The caller must check both first.</p>
     *
     * @param tokenId         the ID of the reset token
     * @param userId          the ID of the user whose password is changed
     * @param newPasswordHash the hash of the new password; never pass the plain password
     * @return {@code true} if the changes were saved; {@code false} if the token does not exist or was
     *         already used
     * @throws SQLException if a database error occurs; the changes are rolled back
     */
    public boolean consumeResetTokenAndResetPassword(int tokenId, int userId, String newPasswordHash)
            throws SQLException {
        Connection conn = Database.getConnection();
        try {
            conn.setAutoCommit(false);

            String markUsed = "UPDATE password_reset_tokens SET used = 1 WHERE id = ? AND used = 0;";
            int updatedTokens;
            try (PreparedStatement ps = conn.prepareStatement(markUsed)) {
                ps.setInt(1, tokenId);
                updatedTokens = ps.executeUpdate();
            }
            if (updatedTokens == 0) {
                conn.rollback();
                return false;
            }

            String updatePassword = "UPDATE users SET password_hash = ? WHERE id = ?;";
            try (PreparedStatement ps = conn.prepareStatement(updatePassword)) {
                ps.setString(1, newPasswordHash);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }

            String revokeSessions = "UPDATE remember_tokens SET revoked = 1 WHERE user_id = ?;";
            try (PreparedStatement ps = conn.prepareStatement(revokeSessions)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            throw e;
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            conn.close();
        }
    }
}
