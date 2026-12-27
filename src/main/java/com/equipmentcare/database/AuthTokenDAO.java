package com.equipmentcare.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * Saves and reads the secret codes (tokens) that are used to sign in and to reset passwords.
 *
 * <p>There are two kinds of token, and each kind has its own database table:</p>
 * <ul>
 *   <li><strong>Remember-Me token</strong> ({@code remember_tokens}): keeps a user signed in, so
 *       they do not have to type their password every time.</li>
 *   <li><strong>Password reset token</strong> ({@code password_reset_tokens}): lets a user choose a
 *       new password. It works only once.</li>
 * </ul>
 *
 * <p>For safety, the real tokens are never saved. Only a hash is saved, which is a scrambled copy
 * that cannot be turned back into the real token.</p>
 *
 * <p>The find methods also return tokens that are too old or no longer allowed. Always check this
 * before you accept a token.</p>
 *
 * <p>Times are saved in UTC (world standard time), so they stay correct if the computer's time zone
 * changes. The methods of this class take and return times in the computer's own time zone.</p>
 */
public class AuthTokenDAO {

    /**
     * One Remember-Me token from the database.
     *
     * @param id            the number that identifies this token
     * @param userId        the ID of the user who owns the token
     * @param selector      the part of the token that is used to find it; it is not secret
     * @param validatorHash the scrambled copy of the secret part of the token
     * @param expiresAt     the time when the token stops working
     * @param revoked       {@code true} if the token was cancelled
     */
    public record RememberTokenRecord(int id, int userId, String selector, String validatorHash,
                                      LocalDateTime expiresAt, boolean revoked) {
    }

    /**
     * One password reset token from the database.
     *
     * @param id        the number that identifies this token
     * @param userId    the ID of the user who owns the token
     * @param tokenHash the scrambled copy of the token
     * @param expiresAt the time when the token stops working
     * @param used      {@code true} if the token was already used or was cancelled
     */
    public record ResetTokenRecord(int id, int userId, String tokenHash, LocalDateTime expiresAt, boolean used) {
    }

    /**
     * Saves a new Remember-Me token.
     *
     * @param userId        the ID of the user who owns the token
     * @param selector      the part of the token that is used to find it
     * @param validatorHash the scrambled copy of the secret part; never give the real secret here
     * @param expiresAt     the time when the token stops working; it cannot be {@code null}
     * @throws SQLException if the token cannot be saved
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
            ps.setString(4, toStoredTime(expiresAt));
            ps.setString(5, Instant.now().toString());
            ps.executeUpdate();
        }
    }

    /**
     * Finds a Remember-Me token.
     *
     * <p>Before you sign the user in, check that the token is not too old, that it was not
     * cancelled, and that its secret part is correct.</p>
     *
     * @param selector the part of the token that is used to find it
     * @return the token, or {@code null} if it was not found
     * @throws SQLException if the database cannot be read or the saved time is not valid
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
                        toLocalTime(readStoredTime(rs.getString("expires_at"))),
                        rs.getInt("revoked") == 1
                );
            }
        }
    }

    /**
     * Cancels one Remember-Me token, for example when the user signs out. Nothing happens if the
     * token is not found.
     *
     * @param selector the part of the token that is used to find it
     * @throws SQLException if the change cannot be saved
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
     * Cancels all the Remember-Me tokens of a user. The user must then type their password the next
     * time they sign in.
     *
     * @param userId the ID of the user
     * @throws SQLException if the change cannot be saved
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
     * Cancels all the password reset tokens that a user has not used yet.
     *
     * @param userId the ID of the user
     * @throws SQLException if the change cannot be saved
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
     * Saves a new password reset token.
     *
     * <p>The user's older reset tokens keep working. To cancel them, call
     * {@link #invalidatePendingResetTokensForUser(int)} first.</p>
     *
     * @param userId    the ID of the user who owns the token
     * @param tokenHash the scrambled copy of the token; never give the real token here
     * @param expiresAt the time when the token stops working; it cannot be {@code null}
     * @throws SQLException if the token cannot be saved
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
            ps.setString(3, toStoredTime(expiresAt));
            ps.setString(4, Instant.now().toString());
            ps.executeUpdate();
        }
    }

    /**
     * Finds a password reset token.
     *
     * <p>Before you accept the token, check that it is not too old and that it was not used.</p>
     *
     * @param tokenHash the scrambled copy of the token to look for
     * @return the token, or {@code null} if it was not found
     * @throws SQLException if the database cannot be read or the saved time is not valid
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
                        toLocalTime(readStoredTime(rs.getString("expires_at"))),
                        rs.getInt("used") == 1
                );
            }
        }
    }

    /**
     * Changes a user's password with a password reset token.
     *
     * <p>The token must belong to the user, must not be used already, and must not be too old. If
     * everything is correct, this method:</p>
     * <ol>
     *   <li>saves the new password,</li>
     *   <li>cancels this token and all the other reset tokens of the user, and</li>
     *   <li>cancels all the Remember-Me tokens of the user, so every device must sign in again.</li>
     * </ol>
     *
     * <p>Either all of these changes are saved or none of them are.</p>
     *
     * @param tokenId         the ID of the password reset token
     * @param userId          the ID of the user whose password is changed
     * @param newPasswordHash the scrambled copy of the new password; never give the real password here
     * @return {@code true} if the password was changed; {@code false} if the token cannot be used or
     *         the user does not exist
     * @throws SQLException if a database error happens; nothing is changed in that case
     */
    public boolean consumeResetTokenAndResetPassword(int tokenId, int userId, String newPasswordHash)
            throws SQLException {
        Connection conn = Database.getConnection();
        try {
            conn.setAutoCommit(false);

            // Mark the token as used first, so that two requests cannot use it at the same time.
            String markUsed = "UPDATE password_reset_tokens SET used = 1 WHERE id = ? AND user_id = ? AND used = 0;";
            int updatedTokens;
            try (PreparedStatement ps = conn.prepareStatement(markUsed)) {
                ps.setInt(1, tokenId);
                ps.setInt(2, userId);
                updatedTokens = ps.executeUpdate();
            }
            if (updatedTokens == 0 || isResetTokenExpired(conn, tokenId)) {
                conn.rollback();
                return false;
            }

            String updatePassword = "UPDATE users SET password_hash = ? WHERE id = ?;";
            int updatedUsers;
            try (PreparedStatement ps = conn.prepareStatement(updatePassword)) {
                ps.setString(1, newPasswordHash);
                ps.setInt(2, userId);
                updatedUsers = ps.executeUpdate();
            }
            if (updatedUsers == 0) {
                conn.rollback();
                return false;
            }

            String cancelOtherTokens = "UPDATE password_reset_tokens SET used = 1 WHERE user_id = ? AND used = 0;";
            try (PreparedStatement ps = conn.prepareStatement(cancelOtherTokens)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }

            String revokeSessions = "UPDATE remember_tokens SET revoked = 1 WHERE user_id = ?;";
            try (PreparedStatement ps = conn.prepareStatement(revokeSessions)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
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

    /**
     * Checks whether a password reset token is too old to use.
     *
     * @param conn    the open database connection to use
     * @param tokenId the ID of the token
     * @return {@code true} if the token is too old or does not exist; {@code false} if it still works
     * @throws SQLException if the database cannot be read or the saved time is not valid
     */
    private static boolean isResetTokenExpired(Connection conn, int tokenId) throws SQLException {
        String sql = "SELECT expires_at FROM password_reset_tokens WHERE id = ?;";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tokenId);
            try (ResultSet rs = ps.executeQuery()) {
                return !rs.next() || !readStoredTime(rs.getString("expires_at")).isAfter(Instant.now());
            }
        }
    }

    /**
     * Changes a time to the text that is saved in the database.
     *
     * @param time the time in the computer's own time zone
     * @return the same time in UTC, for example "2026-01-31T14:05:00Z"
     */
    private static String toStoredTime(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toString();
    }

    /**
     * Reads a time that was saved in the database.
     *
     * <p>New times end with "Z", which means UTC. Older versions of the app saved times without it,
     * in the computer's own time zone. Both kinds can be read.</p>
     *
     * @param text the saved text
     * @return the time
     * @throws SQLException if the text is missing or is not a valid time
     */
    private static Instant readStoredTime(String text) throws SQLException {
        if (text == null) {
            throw new SQLException("A saved token has no expiry time.");
        }
        try {
            return text.endsWith("Z")
                    ? Instant.parse(text)
                    : LocalDateTime.parse(text).atZone(ZoneId.systemDefault()).toInstant();
        } catch (DateTimeParseException e) {
            throw new SQLException("A saved token has an expiry time that is not valid.", e);
        }
    }

    /**
     * Changes a time to the computer's own time zone.
     *
     * @param time the time to change
     * @return the same time in the computer's own time zone
     */
    private static LocalDateTime toLocalTime(Instant time) {
        return LocalDateTime.ofInstant(time, ZoneId.systemDefault());
    }
}
