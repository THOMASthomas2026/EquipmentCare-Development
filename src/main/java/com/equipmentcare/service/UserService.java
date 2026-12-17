package com.equipmentcare.service;

import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/**
 * Business logic and validation layer for user management, public student registration, and self-service profiles.
 */
public class UserService {

    private final UserDAO userDAO;
    private final ProfilePhotoService photoService;
    private final AuthTokenDAO tokenDAO;

    public UserService() {
        this(new UserDAO(), new ProfilePhotoService(), new AuthTokenDAO());
    }

    public UserService(UserDAO userDAO) {
        this(userDAO, new ProfilePhotoService(userDAO), new AuthTokenDAO());
    }

    public UserService(UserDAO userDAO, ProfilePhotoService photoService, AuthTokenDAO tokenDAO) {
        this.userDAO = userDAO;
        this.photoService = photoService;
        this.tokenDAO = tokenDAO;
    }

    /**
     * Public self-registration endpoint. Strictly creates STUDENT accounts only.
     */
    public User registerStudent(String fullName, String username, String email,
                                String password, String confirmPassword,
                                boolean acceptedTerms, Path optionalPhotoFile) throws SQLException, IOException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        String trimmedUser = username.trim();
        if (!trimmedUser.matches("^[A-Za-z0-9._-]{3,32}$")) {
            throw new IllegalArgumentException(
                    "Username must be 3–32 characters using only letters, numbers, '.', '_', or '-'.");
        }
        if (email == null || email.isBlank() || !AuthService.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        AuthService.validateStrongPassword(password);
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password and confirmation password do not match.");
        }
        if (!acceptedTerms) {
            throw new IllegalArgumentException("You must accept the EquipmentCare usage policy to register.");
        }

        if (userDAO.existsByUsername(trimmedUser, null)) {
            throw new IllegalArgumentException("Username '" + trimmedUser + "' is already taken.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (userDAO.existsByEmail(normalizedEmail, null)) {
            throw new IllegalArgumentException("An account with email '" + normalizedEmail + "' already exists.");
        }

        // Validate optional photo BEFORE creating the user row
        if (optionalPhotoFile != null) {
            photoService.validateAndLoadImage(optionalPhotoFile);
        }

        User student = new User(
                fullName.trim(),
                trimmedUser.toLowerCase(),
                AuthService.hashPassword(password),
                Role.STUDENT,
                User.STATUS_ACTIVE,
                null
        );
        student.setEmail(normalizedEmail);
        student.setEmailVerified(false);

        User created = userDAO.insert(student);
        if (optionalPhotoFile != null) {
            String storedPath = photoService.savePhotoForNewUser(created.getId(), optionalPhotoFile);
            created.setProfilePhotoPath(storedPath);
        }
        return created;
    }

    /**
     * Allows the authenticated user to update only their own allowed profile details (never role or status).
     */
    public User updateOwnProfile(String fullName, String email) throws SQLException {
        User current = AccessControlService.requireAuthenticated();
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email == null || email.isBlank() || !AuthService.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (userDAO.existsByEmail(normalizedEmail, current.getId())) {
            throw new IllegalArgumentException("Email '" + normalizedEmail + "' is already in use by another account.");
        }

        User existing = userDAO.findById(current.getId());
        if (existing == null) {
            throw new IllegalArgumentException("User account no longer exists.");
        }
        boolean emailChanged = !normalizedEmail.equalsIgnoreCase(existing.getEmail());
        existing.setFullName(fullName.trim());
        existing.setEmail(normalizedEmail);
        if (emailChanged) {
            existing.setEmailVerified(false);
        }
        userDAO.update(existing);
        AuthService.refreshCurrentUser();
        return AuthService.getCurrentUser();
    }

    /**
     * Allows the authenticated user to change their own password after verifying their current password.
     */
    public void changeOwnPassword(String currentPassword, String newPassword, String confirmPassword)
            throws SQLException {
        User current = AccessControlService.requireAuthenticated();
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Please enter your current password.");
        }
        User existing = userDAO.findById(current.getId());
        if (existing == null || !AuthService.verifyPassword(currentPassword, existing.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        AuthService.validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }
        existing.setPasswordHash(AuthService.hashPassword(newPassword));
        userDAO.update(existing);
        tokenDAO.revokeAllRememberTokensForUser(existing.getId());
        AuthService.refreshCurrentUser();
    }

    public List<User> getAllUsers() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.findAll();
    }

    public List<User> searchUsers(String query, Role roleFilter, String statusFilter) throws SQLException {
        AccessControlService.requireAdmin();
        String q = query == null ? "" : query.trim().toLowerCase();
        return userDAO.findAll().stream()
                .filter(u -> q.isEmpty()
                        || u.getFullName().toLowerCase().contains(q)
                        || u.getUsername().toLowerCase().contains(q)
                        || u.getEmail().toLowerCase().contains(q)
                        || u.getTechnicianName().toLowerCase().contains(q))
                .filter(u -> roleFilter == null || u.getRole() == roleFilter)
                .filter(u -> statusFilter == null || statusFilter.isBlank()
                        || "All".equalsIgnoreCase(statusFilter)
                        || u.getStatus().equalsIgnoreCase(statusFilter))
                .toList();
    }

    public User createUser(String fullName, String username, String rawPassword,
                           Role role, String status, Integer technicianId) throws SQLException {
        return createUser(fullName, username, "", rawPassword, role, status, technicianId);
    }

    public User createUser(String fullName, String username, String email, String rawPassword,
                           Role role, String status, Integer technicianId) throws SQLException {
        AccessControlService.requireAdmin();
        validateCommonFields(fullName, username, email, role, status, technicianId, null);

        if (rawPassword == null || rawPassword.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters long.");
        }

        Integer normalizedTechId = role == Role.TECHNICIAN ? technicianId : null;
        User user = new User(
                fullName.trim(),
                username.trim().toLowerCase(),
                AuthService.hashPassword(rawPassword),
                role,
                normalizeStatus(status),
                normalizedTechId
        );
        user.setEmail(email == null ? "" : email.trim().toLowerCase());
        return userDAO.insert(user);
    }

    public boolean updateUser(int userId, String fullName, String username, String optionalNewPassword,
                              Role role, String status, Integer technicianId) throws SQLException {
        return updateUser(userId, fullName, username, null, optionalNewPassword, role, status, technicianId);
    }

    public boolean updateUser(int userId, String fullName, String username, String email, String optionalNewPassword,
                              Role role, String status, Integer technicianId) throws SQLException {
        User admin = AccessControlService.requireAdmin();
        if (userId <= 0) {
            throw new IllegalArgumentException("Please select an existing user to update.");
        }

        User existing = userDAO.findById(userId);
        if (existing == null) {
            throw new IllegalArgumentException("Selected user account no longer exists.");
        }

        String effectiveEmail = email != null ? email : existing.getEmail();
        validateCommonFields(fullName, username, effectiveEmail, role, status, technicianId, userId);

        String normalizedStatus = normalizeStatus(status);
        if (userId == admin.getId()) {
            if (User.STATUS_DISABLED.equals(normalizedStatus)) {
                throw new IllegalArgumentException("You cannot disable your own administrator account.");
            }
            if (role != Role.ADMIN) {
                throw new IllegalArgumentException("You cannot remove your own administrator role.");
            }
        }

        String passwordHash = existing.getPasswordHash();
        if (optionalNewPassword != null && !optionalNewPassword.isBlank()) {
            if (optionalNewPassword.length() < 4) {
                throw new IllegalArgumentException("New password must be at least 4 characters long.");
            }
            passwordHash = AuthService.hashPassword(optionalNewPassword);
        }

        existing.setFullName(fullName.trim());
        existing.setUsername(username.trim().toLowerCase());
        existing.setEmail(effectiveEmail == null ? "" : effectiveEmail.trim().toLowerCase());
        existing.setPasswordHash(passwordHash);
        existing.setRole(role);
        existing.setStatus(normalizedStatus);
        existing.setTechnicianId(role == Role.TECHNICIAN ? technicianId : null);

        return userDAO.update(existing);
    }

    public boolean resetPassword(int userId, String newPassword) throws SQLException {
        AccessControlService.requireAdmin();
        if (userId <= 0) {
            throw new IllegalArgumentException("Please select an existing user.");
        }
        if (newPassword == null || newPassword.length() < 4) {
            throw new IllegalArgumentException("New password must be at least 4 characters long.");
        }
        User existing = userDAO.findById(userId);
        if (existing == null) {
            throw new IllegalArgumentException("Selected user account no longer exists.");
        }
        existing.setPasswordHash(AuthService.hashPassword(newPassword));
        boolean updated = userDAO.update(existing);
        if (updated) {
            tokenDAO.revokeAllRememberTokensForUser(userId);
        }
        return updated;
    }

    public boolean setAccountStatus(int userId, String status) throws SQLException {
        User admin = AccessControlService.requireAdmin();
        String normalizedStatus = normalizeStatus(status);
        if (userId == admin.getId() && User.STATUS_DISABLED.equals(normalizedStatus)) {
            throw new IllegalArgumentException("You cannot disable your own active administrator session.");
        }
        boolean updated = userDAO.updateStatus(userId, normalizedStatus);
        if (updated && User.STATUS_DISABLED.equals(normalizedStatus)) {
            tokenDAO.revokeAllRememberTokensForUser(userId);
        }
        return updated;
    }

    public int getTotalUserCount() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countAll();
    }

    public int getUserCountByRole(Role role) throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countByRole(role);
    }

    private void validateCommonFields(String fullName, String username, String email, Role role,
                                      String status, Integer technicianId, Integer excludeUserId)
            throws SQLException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        String trimmedUser = username.trim();
        if (trimmedUser.length() < 3 || trimmedUser.contains(" ")) {
            throw new IllegalArgumentException("Username must be at least 3 characters without spaces.");
        }
        if (email != null && !email.isBlank() && !AuthService.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid email address or leave it blank.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
        }
        normalizeStatus(status);

        if (userDAO.existsByUsername(trimmedUser, excludeUserId)) {
            throw new IllegalArgumentException("Username '" + trimmedUser + "' is already taken.");
        }
        if (email != null && !email.isBlank() && userDAO.existsByEmail(email, excludeUserId)) {
            throw new IllegalArgumentException("Email '" + email.trim() + "' is already registered.");
        }

        if (role == Role.TECHNICIAN) {
            if (technicianId == null || technicianId <= 0) {
                throw new IllegalArgumentException(
                        "A Technician user account must be linked to a Technician profile.");
            }
            if (userDAO.isTechnicianLinkedToOtherUser(technicianId, excludeUserId)) {
                throw new IllegalArgumentException(
                        "The selected technician profile is already linked to another user account.");
            }
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Account status is required.");
        }
        String upper = status.trim().toUpperCase();
        if (!User.STATUS_ACTIVE.equals(upper) && !User.STATUS_DISABLED.equals(upper)) {
            throw new IllegalArgumentException("Account status must be ACTIVE or DISABLED.");
        }
        return upper;
    }
}
