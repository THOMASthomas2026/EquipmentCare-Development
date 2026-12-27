package com.equipmentcare.service;

import com.equipmentcare.database.EquipmentDAO;
import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.database.TechnicianDAO;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.model.Models.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business logic, workflow transition rules, validation, and RBAC enforcement
 * for maintenance requests and repair records.
 */
public class MaintenanceService {

    public static final Set<String> VALID_STATUSES =
            Set.of("Pending", "Assigned", "In Progress", "Resolved", "Cancelled", "Rejected");
    public static final Set<String> VALID_PRIORITIES =
            Set.of("Low", "Medium", "High", "Critical");

    private final MaintenanceDAO maintenanceDAO;
    private final EquipmentDAO equipmentDAO;
    private final TechnicianDAO technicianDAO;

    /** Creates the service with the standard maintenance, equipment, and technician data access objects. */
    public MaintenanceService() {
        this(new MaintenanceDAO(), new EquipmentDAO(), new TechnicianDAO());
    }

    /**
     * Creates the service with an injected maintenance data access object and standard supporting DAOs.
     *
     * @param maintenanceDAO data access object for maintenance requests and records
     */
    public MaintenanceService(final MaintenanceDAO maintenanceDAO) {
        this(maintenanceDAO, new EquipmentDAO(), new TechnicianDAO());
    }

    /**
     * Creates the service with injected persistence collaborators.
     *
     * @param maintenanceDAO data access object for maintenance requests and records
     * @param equipmentDAO data access object used to validate equipment references
     * @param technicianDAO data access object used to validate technician assignments
     */
    public MaintenanceService(
            final MaintenanceDAO maintenanceDAO, final EquipmentDAO equipmentDAO, final TechnicianDAO technicianDAO) {
        this.maintenanceDAO = maintenanceDAO;
        this.equipmentDAO = equipmentDAO;
        this.technicianDAO = technicianDAO;
    }

    /**
     * Retrieves all maintenance requests for an administrator.
     *
     * @return all maintenance requests
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<MaintenanceRequest> getAllRequests() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRequests();
    }

    /**
     * Retrieves current-user-visible maintenance requests, optionally filtered by status.
     *
     * @param status status filter, or blank or {@code "All"} for all visible requests
     * @return requests visible to the current user
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is unauthenticated or lacks a technician profile
     */
    public List<MaintenanceRequest> getRequestsByStatus(final String status) throws SQLException {
        return getRequestsForCurrentUser(status);
    }

    /**
     * Returns only the maintenance requests visible to the currently authenticated user's role.
     *
     * @param status status filter, or blank or {@code "All"} for all visible requests
     * @return requests visible to the current user
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is unauthenticated or lacks a technician profile
     */
    public List<MaintenanceRequest> getRequestsForCurrentUser(final String status) throws SQLException {
        User user = AccessControlService.requireAuthenticated();
        boolean all = status == null || status.isBlank() || "All".equalsIgnoreCase(status);

        return switch (user.getRole()) {
            case ADMIN -> all ? maintenanceDAO.findAllRequests() : maintenanceDAO.findRequestsByStatus(status);
            case TECHNICIAN -> {
                AccessControlService.requireTechnicianWithProfile();
                yield maintenanceDAO.findRequestsByTechnician(user.getTechnicianId(), status);
            }
            case STUDENT -> maintenanceDAO.findRequestsBySubmitter(user.getId(), status);
        };
    }

    /**
     * Finds a request by identifier and checks that the current user may view it.
     *
     * @param requestId maintenance request identifier
     * @return the request, or {@code null} when no request has that identifier
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user cannot view the request
     */
    public MaintenanceRequest getRequestById(final int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return null;
        }
        AccessControlService.requireCanViewRequest(request);
        return request;
    }

    /**
     * Retrieves the newest requests visible to the current user, limited to the requested count.
     *
     * @param limit maximum number of requests to return
     * @return the newest visible requests up to the limit
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is unauthenticated or lacks a technician profile
     */
    public List<MaintenanceRequest> getRecentRequests(final int limit) throws SQLException {
        User user = AccessControlService.requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return maintenanceDAO.findRecentRequests(limit);
        }
        List<MaintenanceRequest> scoped = getRequestsForCurrentUser("All");
        return scoped.size() > limit ? scoped.subList(0, limit) : scoped;
    }

    /**
     * Retrieves requests for an equipment item, restricted to administrators and technicians.
     *
     * @param equipmentId equipment identifier
     * @return requests associated with the equipment
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is not an administrator or technician
     */
    public List<MaintenanceRequest> getRequestsForEquipment(final int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return maintenanceDAO.findRequestsByEquipmentId(equipmentId);
    }

    /**
     * Retrieves repair records for an equipment item.
     *
     * @param equipmentId equipment identifier
     * @return repair records associated with the equipment
     * @throws SQLException if the record query fails
     * @throws SecurityException if the current user is not an administrator or technician
     */
    public List<MaintenanceRecord> getRecordsForEquipment(final int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return maintenanceDAO.findRecordsByEquipmentId(equipmentId);
    }

    /**
     * Retrieves requests that are overdue according to the supplied threshold.
     *
     * @param overdueDaysThreshold number of days used to determine whether a request is overdue
     * @return overdue requests
     * @throws SQLException if the request query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<MaintenanceRequest> getOverdueRequests(final int overdueDaysThreshold) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRequests().stream()
                .filter(r -> r.isOverdue(overdueDaysThreshold))
                .toList();
    }

    /**
     * Creates a maintenance request after applying the current user's role-specific defaults and validation.
     *
     * @param request request details to create
     * @return the inserted request
     * @throws IllegalArgumentException if the request or its required fields are invalid
     * @throws SQLException if equipment validation or persistence fails
     * @throws SecurityException if the current user's role cannot create the requested assignment or status
     */
    public MaintenanceRequest createRequest(final MaintenanceRequest request) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.STUDENT);
        if (request == null) {
            throw new IllegalArgumentException("Maintenance request details cannot be empty.");
        }

        if (user.getRole() == Role.STUDENT) {
            if (request.getTechnicianId() != null) {
                throw new SecurityException("Students cannot assign technicians to maintenance requests.");
            }
            if (request.getStatus() != null && !request.getStatus().isBlank()
                    && !"Pending".equals(request.getStatus())) {
                throw new SecurityException("Students cannot set custom maintenance request statuses.");
            }
            request.setSubmittedByUserId(user.getId());
            request.setTechnicianId(null);
            request.setStatus("Pending");
            if (request.getRequestDate() == null) {
                request.setRequestDate(LocalDate.now());
            }
        } else {
            if (request.getSubmittedByUserId() == null) {
                request.setSubmittedByUserId(user.getId());
            }
            normalizeStatusAndTimestamps(request, null);
        }

        validateRequest(request, true);
        return maintenanceDAO.insertRequest(request);
    }

    /**
     * Updates a request, restricting technicians to permitted status-only changes.
     *
     * @param request updated request details
     * @return {@code true} if the request was updated
     * @throws IllegalArgumentException if the request is invalid or no matching request exists
     * @throws SQLException if request validation or persistence fails
     * @throws SecurityException if the current user cannot update the request
     */
    public boolean updateRequest(final MaintenanceRequest request) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (request == null || request.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing maintenance request to update.");
        }

        MaintenanceRequest existing = maintenanceDAO.findRequestById(request.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + request.getId() + " was not found.");
        }

        if (user.getRole() == Role.TECHNICIAN) {
            AccessControlService.requireCanUpdateRequestAsTechnician(existing, request.getStatus());
            validateTransition(existing.getStatus(), request.getStatus(), true);
            return maintenanceDAO.updateRequestStatusOnly(existing.getId(), request.getStatus());
        }

        // ADMIN update
        if (request.getSubmittedByUserId() == null) {
            request.setSubmittedByUserId(existing.getSubmittedByUserId());
        }
        if (request.getAssignedDate() == null) {
            request.setAssignedDate(existing.getAssignedDate());
        }
        if (request.getStartedDate() == null) {
            request.setStartedDate(existing.getStartedDate());
        }
        if (request.getResolvedDate() == null) {
            request.setResolvedDate(existing.getResolvedDate());
        }
        normalizeStatusAndTimestamps(request, existing);
        validateRequest(request, false);
        validateTransition(existing.getStatus(), request.getStatus(), false);
        return maintenanceDAO.updateRequest(request);
    }

    /**
     * Assigns or unassigns a technician and optionally updates the due date and priority.
     *
     * @param requestId maintenance request identifier
     * @param technicianId technician identifier, or {@code null} to unassign
     * @param dueDate new due date, or {@code null} to preserve the current date
     * @param priority priority to apply when it is valid, or {@code null} to preserve the current priority
     * @return {@code true} if the request was updated
     * @throws IllegalArgumentException if the request is missing, closed, or the technician is invalid
     * @throws SQLException if request validation or persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean assignTechnician(
            final int requestId, final Integer technicianId, final LocalDate dueDate, final String priority)
            throws SQLException {
        AccessControlService.requireAdmin();
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + requestId + " was not found.");
        }
        if ("Cancelled".equals(existing.getStatus()) || "Rejected".equals(existing.getStatus())) {
            throw new IllegalArgumentException("Cannot assign a technician to a closed (" + existing.getStatus() + ") request.");
        }
        if (technicianId != null) {
            Technician tech = technicianDAO.findById(technicianId);
            if (tech == null) {
                throw new IllegalArgumentException("Selected technician does not exist.");
            }
            if (!tech.isActive()) {
                throw new IllegalArgumentException("Technician '" + tech.getFullName() + "' is currently deactivated.");
            }
        }
        existing.setTechnicianId(technicianId);
        if (dueDate != null) {
            existing.setDueDate(dueDate);
        }
        if (priority != null && VALID_PRIORITIES.contains(priority)) {
            existing.setPriority(priority);
        }
        if (technicianId != null && "Pending".equals(existing.getStatus())) {
            existing.setStatus("Assigned");
            if (existing.getAssignedDate() == null) {
                existing.setAssignedDate(LocalDate.now());
            }
        } else if (technicianId == null && "Assigned".equals(existing.getStatus())) {
            existing.setStatus("Pending");
        }
        validateRequest(existing, false);
        return maintenanceDAO.updateRequest(existing);
    }

    /**
     * Rejects an open request with a required explanation.
     *
     * @param requestId maintenance request identifier
     * @param reason explanation for rejecting the request
     * @return {@code true} if the request status was updated
     * @throws IllegalArgumentException if the request is missing, closed, or the reason is blank
     * @throws SQLException if the status update fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean rejectRequest(final int requestId, final String reason) throws SQLException {
        AccessControlService.requireAdmin();
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + requestId + " was not found.");
        }
        if (existing.isClosed()) {
            throw new IllegalArgumentException("Request #" + requestId + " is already " + existing.getStatus() + ".");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Please provide a reason for rejecting this request.");
        }
        return maintenanceDAO.updateRequestStatusAndTimestamps(
                requestId, "Rejected", null, LocalDate.now(), reason.trim());
    }

    /**
     * Cancels the current student's request, using a default explanation when none is supplied.
     *
     * @param requestId maintenance request identifier
     * @param reason optional cancellation explanation
     * @return {@code true} if the request status was updated
     * @throws IllegalArgumentException if the request is missing or cannot be cancelled in its current state
     * @throws SQLException if the status update fails
     * @throws SecurityException if the current user is not allowed to cancel the request
     */
    public boolean cancelMyRequest(final int requestId, final String reason) throws SQLException {
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        AccessControlService.requireCanCancelRequest(existing);
        String summary = (reason == null || reason.isBlank())
                ? "Cancelled by requester."
                : "Cancelled: " + reason.trim();
        return maintenanceDAO.updateRequestStatusAndTimestamps(
                requestId, "Cancelled", null, LocalDate.now(), summary);
    }

    /**
     * Updates the assigned technician's request status without a resolution summary.
     *
     * @param requestId maintenance request identifier
     * @param newStatus requested status
     * @return {@code true} if the request status was updated
     * @throws IllegalArgumentException if the request or status transition is invalid
     * @throws SQLException if the status update fails
     * @throws SecurityException if the current user is not the assigned technician
     */
    public boolean updateMyAssignedRequestStatus(final int requestId, final String newStatus) throws SQLException {
        return updateMyAssignedRequestStatus(requestId, newStatus, null);
    }

    /**
     * Updates the assigned technician's request status and optional resolution summary.
     *
     * @param requestId maintenance request identifier
     * @param newStatus requested status
     * @param resolutionSummary optional summary of the resolution
     * @return {@code true} if the request status was updated
     * @throws IllegalArgumentException if the request or status transition is invalid
     * @throws SQLException if the status update fails
     * @throws SecurityException if the current user is not the assigned technician
     */
    public boolean updateMyAssignedRequestStatus(
            final int requestId, final String newStatus, final String resolutionSummary)
            throws SQLException {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + requestId + " was not found.");
        }
        if (existing.getTechnicianId() == null || !existing.getTechnicianId().equals(techUser.getTechnicianId())) {
            throw new SecurityException("Access denied: request #" + requestId + " is not assigned to you.");
        }
        AccessControlService.requireCanUpdateRequestAsTechnician(existing, newStatus);
        validateTransition(existing.getStatus(), newStatus, true);

        LocalDate started = "In Progress".equals(newStatus) && existing.getStartedDate() == null
                ? LocalDate.now() : null;
        LocalDate resolved = "Resolved".equals(newStatus) && existing.getResolvedDate() == null
                ? LocalDate.now() : null;
        return maintenanceDAO.updateRequestStatusAndTimestamps(
                requestId, newStatus, started, resolved, resolutionSummary);
    }

    /**
     * Deletes a maintenance request by identifier.
     *
     * @param requestId positive maintenance request identifier
     * @return {@code true} if a request was deleted
     * @throws IllegalArgumentException if the identifier is not positive
     * @throws SQLException if the delete operation fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean deleteRequest(final int requestId) throws SQLException {
        AccessControlService.requireAdmin();
        if (requestId <= 0) {
            throw new IllegalArgumentException("Invalid maintenance request ID.");
        }
        return maintenanceDAO.deleteRequest(requestId);
    }

    /**
     * Validates and records repair work against an existing request.
     *
     * @param record repair record details
     * @return the inserted repair record
     * @throws IllegalArgumentException if the record, request, work description, or cost is invalid
     * @throws SQLException if request lookup or persistence fails
     * @throws SecurityException if the current user cannot record work for the request
     */
    public MaintenanceRecord addRepairRecord(final MaintenanceRecord record) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (record == null || record.getRequestId() <= 0) {
            throw new IllegalArgumentException("A valid maintenance request is required for a repair record.");
        }

        MaintenanceRequest request = maintenanceDAO.findRequestById(record.getRequestId());
        if (request == null) {
            throw new IllegalArgumentException("Maintenance request #" + record.getRequestId() + " was not found.");
        }

        if (user.getRole() == Role.TECHNICIAN) {
            AccessControlService.requireTechnicianWithProfile();
            if (request.getTechnicianId() == null || !request.getTechnicianId().equals(user.getTechnicianId())) {
                throw new SecurityException(
                        "Access denied: you can only log repair work for requests assigned to you.");
            }
            record.setTechnicianId(user.getTechnicianId());
        }

        if (record.getActionTaken() == null || record.getActionTaken().isBlank()) {
            throw new IllegalArgumentException("Action taken / work performed is required for a repair record.");
        }
        if (record.getCompletionDate() == null) {
            record.setCompletionDate(LocalDate.now());
        }
        if (record.getCost() < 0) {
            throw new IllegalArgumentException("Repair cost cannot be negative.");
        }
        return maintenanceDAO.insertRecord(record);
    }

    /**
     * Retrieves records for a request visible to the current user.
     *
     * @param requestId maintenance request identifier
     * @return repair records, or an empty list when the request does not exist
     * @throws SQLException if the request or record query fails
     * @throws SecurityException if the current user cannot view the request
     */
    public List<MaintenanceRecord> getRecordsForRequest(final int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return List.of();
        }
        AccessControlService.requireCanViewRequest(request);
        return maintenanceDAO.findRecordsByRequestId(requestId);
    }

    /**
     * Retrieves every repair record for an administrator.
     *
     * @return all repair records
     * @throws SQLException if the record query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<MaintenanceRecord> getAllRepairRecords() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRecords();
    }

    /**
     * Retrieves repair records attributed to the current technician.
     *
     * @return the current technician's repair records
     * @throws SQLException if the record query fails
     * @throws SecurityException if the current user is not a technician with a profile
     */
    public List<MaintenanceRecord> getMyRepairRecords() throws SQLException {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        return maintenanceDAO.findRecordsByTechnician(techUser.getTechnicianId());
    }

    /**
     * Counts all maintenance requests.
     *
     * @return the total request count
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getTotalRequestCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRequests();
    }

    /**
     * Counts requests with the specified status.
     *
     * @param status status to count
     * @return the number of matching requests
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getRequestCountByStatus(final String status) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByStatus(status);
    }

    /**
     * Counts requests with the specified priority.
     *
     * @param priority priority to count
     * @return the number of matching requests
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getRequestCountByPriority(final String priority) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByPriority(priority);
    }

    /**
     * Counts maintenance requests grouped by status.
     *
     * @return counts keyed by request status
     * @throws SQLException if the grouped count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public Map<String, Integer> getRequestCountsByStatus() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsGroupedByStatus();
    }

    /**
     * Retrieves equipment breakdown statistics, limited to the requested number of results.
     *
     * @param limit maximum number of statistics to return
     * @return equipment breakdown statistics
     * @throws SQLException if the statistics query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public List<MaintenanceDAO.EquipmentBreakdownStat> getEquipmentBreakdownStats(final int limit) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findEquipmentBreakdownStats(limit);
    }

    /**
     * Counts all repair records.
     *
     * @return the total repair record count
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getTotalRepairRecordCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRecords();
    }

    /**
     * Sums the cost of all repair records.
     *
     * @return the total repair cost
     * @throws SQLException if the cost query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public double getTotalRepairCost() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.sumTotalRepairCost();
    }

    private void normalizeStatusAndTimestamps(
            final MaintenanceRequest request, final MaintenanceRequest existing) {
        if (request == null) {
            return;
        }
        if (request.getTechnicianId() != null && "Pending".equals(request.getStatus())) {
            request.setStatus("Assigned");
        }
        if (request.getTechnicianId() != null && request.getAssignedDate() == null) {
            request.setAssignedDate(LocalDate.now());
        }
        if ("In Progress".equals(request.getStatus()) && request.getStartedDate() == null) {
            request.setStartedDate(LocalDate.now());
        }
        if (("Resolved".equals(request.getStatus()) || "Cancelled".equals(request.getStatus())
                || "Rejected".equals(request.getStatus())) && request.getResolvedDate() == null) {
            request.setResolvedDate(LocalDate.now());
        }
        if (existing != null && request.getResolutionSummary().isBlank() && !existing.getResolutionSummary().isBlank()) {
            request.setResolutionSummary(existing.getResolutionSummary());
        }
    }

    private void validateTransition(
            final String currentStatus, final String nextStatus, final boolean technicianRole) {
        if (currentStatus == null || currentStatus.equals(nextStatus)) {
            return;
        }
        if ("Cancelled".equals(currentStatus) || "Rejected".equals(currentStatus)) {
            throw new IllegalArgumentException("Closed request (" + currentStatus + ") cannot change status.");
        }
        if (technicianRole) {
            if ("Resolved".equals(currentStatus)) {
                throw new IllegalArgumentException("Resolved requests cannot be reopened by a technician.");
            }
            if ("Pending".equals(currentStatus)) {
                throw new IllegalArgumentException("Unassigned pending requests cannot be updated by a technician.");
            }
        }
    }

    private void validateRequest(final MaintenanceRequest request, final boolean verifyEquipmentExists)
            throws SQLException {
        if (request.getEquipmentId() <= 0) {
            throw new IllegalArgumentException("Please select an equipment item.");
        }
        if (verifyEquipmentExists) {
            Equipment eq = equipmentDAO.findById(request.getEquipmentId());
            if (eq == null) {
                throw new IllegalArgumentException("Selected equipment item does not exist.");
            }
            if (request.getLocation().isBlank()) {
                request.setLocation(eq.getLocation());
            }
        }
        if (request.getProblemDescription() == null || request.getProblemDescription().isBlank()) {
            throw new IllegalArgumentException("Problem description is required.");
        }
        if (request.getPriority() == null || !VALID_PRIORITIES.contains(request.getPriority())) {
            throw new IllegalArgumentException("Please select a valid priority.");
        }
        if (request.getRequestDate() == null) {
            throw new IllegalArgumentException("Request date is required.");
        }
        if (request.getDueDate() != null && request.getDueDate().isBefore(request.getRequestDate())) {
            throw new IllegalArgumentException("Due date cannot be earlier than request date.");
        }
        if (request.getStatus() == null || !VALID_STATUSES.contains(request.getStatus())) {
            throw new IllegalArgumentException("Please select a valid status.");
        }
        if (("Assigned".equals(request.getStatus()) || "In Progress".equals(request.getStatus()))
                && request.getTechnicianId() == null) {
            throw new IllegalArgumentException(
                    "Please assign a technician before setting status to '" + request.getStatus() + "'.");
        }
    }
}
