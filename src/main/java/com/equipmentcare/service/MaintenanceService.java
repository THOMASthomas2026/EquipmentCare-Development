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

    public static final Set<String> VALID_STATUSES = Set.of("Pending", "Assigned", "In Progress", "Resolved",
            "Cancelled", "Rejected");
    public static final Set<String> VALID_PRIORITIES = Set.of("Low", "Medium", "High", "Critical");

    private final MaintenanceDAO maintenanceDAO;
    private final EquipmentDAO equipmentDAO;
    private final TechnicianDAO technicianDAO;

    public MaintenanceService() {
        this(new MaintenanceDAO(), new EquipmentDAO(), new TechnicianDAO());
    }

    public MaintenanceService(MaintenanceDAO maintenanceDAO) {
        this(maintenanceDAO, new EquipmentDAO(), new TechnicianDAO());
    }

    public MaintenanceService(MaintenanceDAO maintenanceDAO, EquipmentDAO equipmentDAO, TechnicianDAO technicianDAO) {
        this.maintenanceDAO = maintenanceDAO;
        this.equipmentDAO = equipmentDAO;
        this.technicianDAO = technicianDAO;
    }

    public List<MaintenanceRequest> getAllRequests() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRequests();
    }

    public List<MaintenanceRequest> getRequestsByStatus(String status) throws SQLException {
        return getRequestsForCurrentUser(status);
    }

    /**
     * Returns only the maintenance requests visible to the currently authenticated
     * user's role.
     */
    public List<MaintenanceRequest> getRequestsForCurrentUser(String status) throws SQLException {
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

    public MaintenanceRequest getRequestById(int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return null;
        }
        AccessControlService.requireCanViewRequest(request);
        return request;
    }

    public List<MaintenanceRequest> getRecentRequests(int limit) throws SQLException {
        User user = AccessControlService.requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return maintenanceDAO.findRecentRequests(limit);
        }
        List<MaintenanceRequest> scoped = getRequestsForCurrentUser("All");
        return scoped.size() > limit ? scoped.subList(0, limit) : scoped;
    }

    public List<MaintenanceRequest> getRequestsForEquipment(int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return maintenanceDAO.findRequestsByEquipmentId(equipmentId);
    }

    public List<MaintenanceRecord> getRecordsForEquipment(int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return maintenanceDAO.findRecordsByEquipmentId(equipmentId);
    }

    public List<MaintenanceRequest> getOverdueRequests(int overdueDaysThreshold) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRequests().stream()
                .filter(r -> r.isOverdue(overdueDaysThreshold))
                .toList();
    }

    public MaintenanceRequest createRequest(MaintenanceRequest request) throws SQLException {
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

    public boolean updateRequest(MaintenanceRequest request) throws SQLException {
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

    public boolean assignTechnician(int requestId, Integer technicianId, LocalDate dueDate, String priority)
            throws SQLException {
        AccessControlService.requireAdmin();
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + requestId + " was not found.");
        }
        if ("Cancelled".equals(existing.getStatus()) || "Rejected".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign a technician to a closed (" + existing.getStatus() + ") request.");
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

    public boolean rejectRequest(int requestId, String reason) throws SQLException {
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

    public boolean cancelMyRequest(int requestId, String reason) throws SQLException {
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        AccessControlService.requireCanCancelRequest(existing);
        String summary = (reason == null || reason.isBlank())
                ? "Cancelled by requester."
                : "Cancelled: " + reason.trim();
        return maintenanceDAO.updateRequestStatusAndTimestamps(
                requestId, "Cancelled", null, LocalDate.now(), summary);
    }

    public boolean updateMyAssignedRequestStatus(int requestId, String newStatus) throws SQLException {
        return updateMyAssignedRequestStatus(requestId, newStatus, null);
    }

    public boolean updateMyAssignedRequestStatus(int requestId, String newStatus, String resolutionSummary)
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
                ? LocalDate.now()
                : null;
        LocalDate resolved = "Resolved".equals(newStatus) && existing.getResolvedDate() == null
                ? LocalDate.now()
                : null;
        return maintenanceDAO.updateRequestStatusAndTimestamps(
                requestId, newStatus, started, resolved, resolutionSummary);
    }

    public boolean deleteRequest(int requestId) throws SQLException {
        AccessControlService.requireAdmin();
        if (requestId <= 0) {
            throw new IllegalArgumentException("Invalid maintenance request ID.");
        }
        return maintenanceDAO.deleteRequest(requestId);
    }

    public MaintenanceRecord addRepairRecord(MaintenanceRecord record) throws SQLException {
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

    public List<MaintenanceRecord> getRecordsForRequest(int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return List.of();
        }
        AccessControlService.requireCanViewRequest(request);
        return maintenanceDAO.findRecordsByRequestId(requestId);
    }

    public List<MaintenanceRecord> getAllRepairRecords() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRecords();
    }

    public List<MaintenanceRecord> getMyRepairRecords() throws SQLException {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        return maintenanceDAO.findRecordsByTechnician(techUser.getTechnicianId());
    }

    public int getTotalRequestCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRequests();
    }

    public int getRequestCountByStatus(String status) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByStatus(status);
    }

    public int getRequestCountByPriority(String priority) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByPriority(priority);
    }

    public Map<String, Integer> getRequestCountsByStatus() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsGroupedByStatus();
    }

    public List<MaintenanceDAO.EquipmentBreakdownStat> getEquipmentBreakdownStats(int limit) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findEquipmentBreakdownStats(limit);
    }

    public int getTotalRepairRecordCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRecords();
    }

    public double getTotalRepairCost() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.sumTotalRepairCost();
    }

    private void normalizeStatusAndTimestamps(MaintenanceRequest request, MaintenanceRequest existing) {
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
        if (existing != null && request.getResolutionSummary().isBlank()
                && !existing.getResolutionSummary().isBlank()) {
            request.setResolutionSummary(existing.getResolutionSummary());
        }
    }

    private void validateTransition(String currentStatus, String nextStatus, boolean technicianRole) {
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

    private void validateRequest(MaintenanceRequest request, boolean verifyEquipmentExists) throws SQLException {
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
