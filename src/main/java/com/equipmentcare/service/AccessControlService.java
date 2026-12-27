package com.equipmentcare.service;

import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import java.util.Arrays;
import java.util.Set;

/**
 * Central role-based access control (RBAC) helper for enforcing authenticated-user,
 * role, ownership, and workflow permissions across protected service operations.
 */
public final class AccessControlService {

    private static final Set<String> TECHNICIAN_UPDATABLE_STATUSES =
            Set.of("Assigned", "In Progress", "Resolved");

    /** Prevents instances of this stateless authorization helper. */
    private AccessControlService() {
    }

    /**
     * Returns the current user after verifying that the user is authenticated and active.
     *
     * @return the authenticated active user
     * @throws SecurityException if no user is authenticated or the account is disabled
     */
    public static User requireAuthenticated() {
        User user = AuthService.getCurrentUser();
        if (user == null) {
            throw new SecurityException("Authentication required. Please sign in first.");
        }
        if (!user.isActive()) {
            throw new SecurityException("Your account is disabled.");
        }
        return user;
    }

    /**
     * Requires the current user to have one of the specified roles.
     *
     * @param allowedRoles roles permitted to perform the operation
     * @return the authenticated user with an allowed role
     * @throws SecurityException if the user is unauthenticated, disabled, or has no allowed role
     */
    public static User requireRole(final Role... allowedRoles) {
        User user = requireAuthenticated();
        boolean allowed = Arrays.stream(allowedRoles).anyMatch(r -> r == user.getRole());
        if (!allowed) {
            throw new SecurityException(
                    "Access denied: role " + user.getRole() + " is not authorized for this action.");
        }
        return user;
    }

    /**
     * Requires the current user to be an active administrator.
     *
     * @return the authenticated administrator
     * @throws SecurityException if the current user is not an active administrator
     */
    public static User requireAdmin() {
        return requireRole(Role.ADMIN);
    }

    /**
     * Requires the current user to be an active technician linked to a technician profile.
     *
     * @return the authenticated technician user
     * @throws SecurityException if the user is not an active technician or has no valid profile link
     */
    public static User requireTechnicianWithProfile() {
        User user = requireRole(Role.TECHNICIAN);
        if (user.getTechnicianId() == null || user.getTechnicianId() <= 0) {
            throw new SecurityException(
                    "Your technician account is not linked to a technician profile. Contact an administrator.");
        }
        return user;
    }

    /**
     * Determines whether a user may view a maintenance request based on their role and ownership.
     *
     * @param user the user to authorize
     * @param request the maintenance request to view
     * @return {@code true} when the user may view the request; {@code false} for null inputs or no access
     */
    public static boolean canViewRequest(final User user, final MaintenanceRequest request) {
        if (user == null || request == null) {
            return false;
        }
        return switch (user.getRole()) {
            case ADMIN -> true;
            case TECHNICIAN -> user.getTechnicianId() != null
                    && user.getTechnicianId().equals(request.getTechnicianId());
            case STUDENT -> request.getSubmittedByUserId() != null
                    && request.getSubmittedByUserId().equals(user.getId());
        };
    }

    /**
     * Requires the current user to be allowed to view the specified maintenance request.
     *
     * @param request the maintenance request to view
     * @throws SecurityException if the user is not authenticated or cannot view the request
     */
    public static void requireCanViewRequest(final MaintenanceRequest request) {
        User user = requireAuthenticated();
        if (!canViewRequest(user, request)) {
            throw new SecurityException("Access denied: you are not authorized to view this maintenance request.");
        }
    }

    /**
     * Requires the current technician to own the request and use a technician-permitted status.
     *
     * @param existing the persisted request being updated
     * @param targetStatus the requested status
     * @throws SecurityException if the user is not the assigned technician or the status is not allowed
     */
    public static void requireCanUpdateRequestAsTechnician(
            final MaintenanceRequest existing, final String targetStatus) {
        User user = requireTechnicianWithProfile();
        if (existing == null || existing.getTechnicianId() == null
                || !existing.getTechnicianId().equals(user.getTechnicianId())) {
            throw new SecurityException("Access denied: this request is not assigned to you.");
        }
        if (targetStatus == null || !TECHNICIAN_UPDATABLE_STATUSES.contains(targetStatus)) {
            throw new SecurityException(
                    "Technicians can only set request status to Assigned, In Progress, or Resolved.");
        }
    }

    /**
     * Requires the current user to be allowed to cancel the specified request.
     *
     * @param existing the persisted request to cancel
     * @throws IllegalArgumentException if the request is missing or a student's request is not pending
     * @throws SecurityException if the current role or ownership does not permit cancellation
     */
    public static void requireCanCancelRequest(final MaintenanceRequest existing) {
        User user = requireAuthenticated();
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request was not found.");
        }
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user.getRole() == Role.STUDENT) {
            if (existing.getSubmittedByUserId() == null
                    || !existing.getSubmittedByUserId().equals(user.getId())) {
                throw new SecurityException("Access denied: you can only cancel your own requests.");
            }
            if (!"Pending".equalsIgnoreCase(existing.getStatus())) {
                throw new IllegalArgumentException(
                        "Only Pending requests can be cancelled. Current status: " + existing.getStatus());
            }
            return;
        }
        throw new SecurityException("Technicians cannot cancel maintenance requests.");
    }

    /**
     * Requires an administrator or the assigned technician to complete a preventive schedule.
     *
     * <p>Administrators may complete any schedule. A technician is rejected only when a non-null
     * log identifies a different technician.</p>
     *
     * @param log the preventive maintenance log, which may be null when no existing log is available
     * @throws SecurityException if the user is not an administrator or technician, or the log is
     *         assigned to another technician
     */
    public static void requireCanCompletePreventive(final PreventiveMaintenanceLog log) {
        User user = requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (user.getRole() == Role.TECHNICIAN) {
            User techUser = requireTechnicianWithProfile();
            if (log != null && log.getTechnicianId() != null
                    && !log.getTechnicianId().equals(techUser.getTechnicianId())) {
                throw new SecurityException("Access denied: this preventive schedule is assigned to another technician.");
            }
        }
    }
}
