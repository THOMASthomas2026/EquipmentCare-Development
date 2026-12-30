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

    /** Creates the service with the standard user, profile-photo, and token collaborators. */
    public UserService() {
        this(new UserDAO(), new ProfilePhotoService(), new AuthTokenDAO());
    }

    /**
     * Creates the service with an injected user data access object and matching collaborators.
     *
     * @param userDAO data access object used to manage users
     */
    public UserService(final UserDAO userDAO) {
        this(userDAO, new ProfilePhotoService(userDAO), new AuthTokenDAO());
    }

    /**
     * Creates the service with injected user, profile-photo, and token collaborators.
     *
     * @param userDAO data access object used to manage users
     * @param photoService service used to validate and store profile photos
     * @param tokenDAO data access object used to manage Remember-Me tokens
     */
    public UserService(
            final UserDAO userDAO, final ProfilePhotoService photoService, final AuthTokenDAO tokenDAO) {
        this.userDAO = userDAO;
        this.photoService = photoService;
        this.tokenDAO = tokenDAO;
    }

    /**
     * Public self-registration endpoint. Strictly creates STUDENT accounts only.
     *
     * @param fullName registrant's full name
     * @param username requested username
     * @param email registrant's email address
     * @param password requested password
     * @param confirmPassword confirmation of the requested password
     * @param acceptedTerms whether the registrant accepted the usage policy
     * @param optionalPhotoFile optional image to use as the profile photo
     * @return the created student account
     * @throws IllegalArgumentException if required details, credentials, terms, or the optional image are invalid
     * @throws IOException if an optional profile image cannot be read or saved
     * @throws SQLException if duplicate checks or account persistence fail
     */
    public User registerStudent(
            final String fullName, final String username, final String email,
            final String password, final String confirmPassword,
            final boolean acceptedTerms, final Path optionalPhotoFile) throws SQLException, IOException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        String normalizedFullName = fullName.trim();
        if (normalizedFullName.length() < 2 || normalizedFullName.length() > 80
                || !normalizedFullName.matches("^[\\p{L}][\\p{L} .'-]*$")) {
            throw new IllegalArgumentException(
                    "Full name must be 2–80 characters and contain letters, spaces, apostrophes, periods, or hyphens only.");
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
                normalizedFullName,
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
     *
     * @param fullName updated full name
     * @param email updated email address
     * @return the refreshed current user
     * @throws IllegalArgumentException if either field is invalid or the email is already in use
     * @throws SQLException if account lookup or persistence fails
     * @throws SecurityException if no active user is authenticated
     */
    public User updateOwnProfile(final String fullName, final String email) throws SQLException {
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
     *
     * @param currentPassword current password for verification
     * @param newPassword requested password
     * @param confirmPassword confirmation of the requested password
     * @throws IllegalArgumentException if the current password is incorrect or the new password is invalid
     * @throws SQLException if account lookup, persistence, or token revocation fails
     * @throws SecurityException if no active user is authenticated
     */
    public void changeOwnPassword(
            final String currentPassword, final String newPassword, final String confirmPassword)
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

    /**
     * Retrieves all user accounts for an administrator.
     *
     * @return all user accounts
     * @throws SQLException if the user query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<User> getAllUsers() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.findAll();
    }

    /**
     * Searches users by name, username, email, or linked technician name, with optional role and status filters.
     *
     * @param query free-text query, or {@code null} or blank to include all names
     * @param roleFilter role to include, or {@code null} for any role
     * @param statusFilter status to include, or {@code null}, blank, or {@code "All"} for any status
     * @return matching user accounts
     * @throws SQLException if the user query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<User> searchUsers(final String query, final Role roleFilter, final String statusFilter)
            throws SQLException {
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

    /**
     * Creates an account for an administrator without assigning an email address.
     *
     * @param fullName user's full name
     * @param username requested username
     * @param rawPassword initial password
     * @param role account role
     * @param status account status
     * @param technicianId technician profile to link when the role is {@link Role#TECHNICIAN}
     * @return the inserted account
     * @throws IllegalArgumentException if account details or the password length are invalid
     * @throws SQLException if uniqueness checks or persistence fail
     * @throws SecurityException if the current user is not an administrator
     */
    public User createUser(
            final String fullName, final String username, final String rawPassword,
            final Role role, final String status, final Integer technicianId) throws SQLException {
        return createUser(fullName, username, "", rawPassword, role, status, technicianId);
    }

    /**
     * Creates an account for an administrator, optionally including an email address.
     *
     * @param fullName user's full name
     * @param username requested username
     * @param email optional email address
     * @param rawPassword initial password
     * @param role account role
     * @param status account status
     * @param technicianId technician profile to link when the role is {@link Role#TECHNICIAN}
     * @return the inserted account
     * @throws IllegalArgumentException if account details, email, or password length are invalid
     * @throws SQLException if uniqueness checks or persistence fail
     * @throws SecurityException if the current user is not an administrator
     */
    public User createUser(
            final String fullName, final String username, final String email, final String rawPassword,
            final Role role, final String status, final Integer technicianId) throws SQLException {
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

    /**
     * Updates an account while preserving its existing email address.
     *
     * @param userId account identifier
     * @param fullName updated full name
     * @param username updated username
     * @param optionalNewPassword replacement password, or blank to retain the current password
     * @param role updated role
     * @param status updated account status
     * @param technicianId technician profile to link when the role is {@link Role#TECHNICIAN}
     * @return {@code true} if the account was updated
     * @throws IllegalArgumentException if the account or updated details are invalid
     * @throws SQLException if account lookup, uniqueness checks, or persistence fail
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean updateUser(
            final int userId, final String fullName, final String username, final String optionalNewPassword,
            final Role role, final String status, final Integer technicianId) throws SQLException {
        return updateUser(userId, fullName, username, null, optionalNewPassword, role, status, technicianId);
    }

    /**
     * Updates an account, including its email address when a non-null email is supplied.
     *
     * @param userId account identifier
     * @param fullName updated full name
     * @param username updated username
     * @param email updated email address, or {@code null} to preserve the current address
     * @param optionalNewPassword replacement password, or blank to retain the current password
     * @param role updated role
     * @param status updated account status
     * @param technicianId technician profile to link when the role is {@link Role#TECHNICIAN}
     * @return {@code true} if the account was updated
     * @throws IllegalArgumentException if the account or updated details are invalid
     * @throws SQLException if account lookup, uniqueness checks, or persistence fail
     * @throws SecurityException if the current user is not an administrator or violates self-update restrictions
     */
    public boolean updateUser(
            final int userId, final String fullName, final String username, final String email,
            final String optionalNewPassword, final Role role, final String status,
            final Integer technicianId) throws SQLException {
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

    /**
     * Replaces an account password and revokes its Remember-Me tokens after a successful update.
     *
     * @param userId account identifier
     * @param newPassword replacement password
     * @return {@code true} if the password was updated
     * @throws IllegalArgumentException if the identifier, password length, or account is invalid
     * @throws SQLException if account lookup, persistence, or token revocation fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean resetPassword(final int userId, final String newPassword) throws SQLException {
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

    /**
     * Sets an account to the supported active or disabled status.
     *
     * @param userId account identifier
     * @param status requested {@code ACTIVE} or {@code DISABLED} status
     * @return {@code true} if the account status was updated
     * @throws IllegalArgumentException if the status is invalid or the administrator would disable their own account
     * @throws SQLException if status persistence or token revocation fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean setAccountStatus(final int userId, final String status) throws SQLException {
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

    /**
     * Counts all user accounts.
     *
     * @return the total user count
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getTotalUserCount() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countAll();
    }

    /**
     * Counts user accounts assigned to a role.
     *
     * @param role role to count
     * @return the number of accounts with that role
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getUserCountByRole(final Role role) throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countByRole(role);
    }

    private void validateCommonFields(
            final String fullName, final String username, final String email, final Role role,
            final String status, final Integer technicianId, final Integer excludeUserId)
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

    private String normalizeStatus(final String status) {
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
