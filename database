package com.equipmentcare.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Data Access Object for revocable Remember-Me session tokens and single-use password reset tokens.
 */
public class AuthTokenDAO {

    public record RememberTokenRecord(int id, int userId, String selector, String validatorHash,
                                      LocalDateTime expiresAt, boolean revoked) {
    }

    public record ResetTokenRecord(int id, int userId, String tokenHash, LocalDateTime expiresAt, boolean used) {
    }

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

    public void revokeRememberTokenBySelector(String selector) throws SQLException {
        String sql = "UPDATE remember_tokens SET revoked = 1 WHERE selector = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, selector);
            ps.executeUpdate();
        }
    }

    public void revokeAllRememberTokensForUser(int userId) throws SQLException {
        String sql = "UPDATE remember_tokens SET revoked = 1 WHERE user_id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public void invalidatePendingResetTokensForUser(int userId) throws SQLException {
        String sql = "UPDATE password_reset_tokens SET used = 1 WHERE user_id = ? AND used = 0;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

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
