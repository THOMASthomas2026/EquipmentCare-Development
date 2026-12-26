package com.equipmentcare.service;

import com.equipmentcare.database.TechnicianDAO;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.model.Models.User;

import java.sql.SQLException;
import java.util.List;

/**
 * Business logic, validation, and RBAC enforcement for technician management.
 */
public class TechnicianService {

    private final TechnicianDAO technicianDAO;

    /** Creates the service with the standard technician data access object. */
    public TechnicianService() {
        this(new TechnicianDAO());
    }

    /**
     * Creates the service with an injected technician data access object.
     *
     * @param technicianDAO data access object used to manage technician records
     */
    public TechnicianService(final TechnicianDAO technicianDAO) {
        this.technicianDAO = technicianDAO;
    }

    /**
     * Retrieves all technician profiles for an administrator.
     *
     * @return all technician profiles
     * @throws SQLException if the technician query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<Technician> getAllTechnicians() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.findAll();
    }

    /**
     * Retrieves technicians currently marked as available.
     *
     * @return available technician profiles
     * @throws SQLException if the technician query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<Technician> getAvailableTechnicians() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.findAvailable();
    }

    /**
     * Retrieves the technician profile linked to the current user.
     *
     * @return the current user's technician profile, or {@code null} if the profile no longer exists
     * @throws SQLException if the profile query fails
     * @throws SecurityException if the current user is not a technician with a profile link
     */
    public Technician getMyTechnicianProfile() throws SQLException {
        User current = AccessControlService.requireTechnicianWithProfile();
        return technicianDAO.findById(current.getTechnicianId());
    }

    /**
     * Validates and creates a technician profile.
     *
     * @param technician technician details to add
     * @return the inserted technician profile
     * @throws IllegalArgumentException if required details or contact fields are invalid
     * @throws SQLException if persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public Technician addTechnician(final Technician technician) throws SQLException {
        AccessControlService.requireAdmin();
        validateTechnician(technician);
        return technicianDAO.insert(technician);
    }

    /**
     * Validates and updates an existing technician profile.
     *
     * @param technician updated technician details, including a positive identifier
     * @return {@code true} if a profile was updated
     * @throws IllegalArgumentException if the profile identifier or details are invalid
     * @throws SQLException if validation or persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean updateTechnician(final Technician technician) throws SQLException {
        AccessControlService.requireAdmin();
        if (technician == null || technician.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing technician to update.");
        }
        validateTechnician(technician);
        return technicianDAO.update(technician);
    }

    /**
     * Changes a technician's active state unless they still have active requests.
     *
     * @param technicianId technician profile identifier
     * @param active {@code true} to activate the profile, {@code false} to deactivate it
     * @return {@code true} if the active state was changed
     * @throws IllegalArgumentException if the identifier is invalid or active requests prevent deactivation
     * @throws SQLException if request lookup or persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean setTechnicianActive(final int technicianId, final boolean active) throws SQLException {
        AccessControlService.requireAdmin();
        if (technicianId <= 0) {
            throw new IllegalArgumentException("Invalid technician ID.");
        }
        if (!active) {
            int activeRequests = technicianDAO.countActiveRequestsForTechnician(technicianId);
            if (activeRequests > 0) {
                throw new IllegalArgumentException(
                        "Cannot deactivate technician while assigned to " + activeRequests
                                + " active maintenance request(s). Reassign or resolve those requests first.");
            }
        }
        return technicianDAO.setActive(technicianId, active);
    }

    /**
     * Deletes a technician profile when it has no active requests.
     *
     * @param technicianId technician profile identifier
     * @return {@code true} if a profile was deleted
     * @throws IllegalArgumentException if the identifier is invalid or active requests prevent deletion
     * @throws SQLException if request lookup or deletion fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean deleteTechnician(final int technicianId) throws SQLException {
        AccessControlService.requireAdmin();
        if (technicianId <= 0) {
            throw new IllegalArgumentException("Invalid technician ID.");
        }
        int activeRequests = technicianDAO.countActiveRequestsForTechnician(technicianId);
        if (activeRequests > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete technician while assigned to " + activeRequests
                            + " active maintenance request(s). Reassign or resolve those requests first.");
        }
        return technicianDAO.delete(technicianId);
    }

    /**
     * Counts all technician profiles.
     *
     * @return the total technician count
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getTotalTechnicianCount() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.countAll();
    }

    /**
     * Counts technician profiles whose availability is marked as {@code "Available"}.
     *
     * @return the available technician count
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getAvailableTechnicianCount() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.countByAvailability("Available");
    }

    private void validateTechnician(final Technician technician) {
        if (technician == null) {
            throw new IllegalArgumentException("Technician details cannot be empty.");
        }
        requireNotBlank(technician.getFullName(), "Full name is required.");
        requireNotBlank(technician.getSpecialization(), "Specialization is required.");
        requireNotBlank(technician.getPhoneNumber(), "Phone number is required.");
        requireNotBlank(technician.getAvailabilityStatus(), "Availability status is required.");

        String digitsOnly = technician.getPhoneNumber().replaceAll("\\D", "");
        if (digitsOnly.length() < 7) {
            throw new IllegalArgumentException("Please enter a valid phone number (at least 7 digits).");
        }
        String email = technician.getEmail();
        if (email != null && !email.isBlank() && (!email.contains("@") || !email.contains("."))) {
            throw new IllegalArgumentException("Please enter a valid email address or leave it blank.");
        }
    }

    private void requireNotBlank(final String value, final String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
