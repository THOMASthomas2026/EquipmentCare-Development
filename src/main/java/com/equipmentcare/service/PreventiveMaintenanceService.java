package com.equipmentcare.service;

import com.equipmentcare.database.EquipmentDAO;
import com.equipmentcare.database.PreventiveMaintenanceDAO;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Business logic and RBAC enforcement for preventive maintenance schedules and service logs.
 */
public class PreventiveMaintenanceService {

    private final PreventiveMaintenanceDAO pmDAO;
    private final EquipmentDAO equipmentDAO;

    /** Creates the service with the standard preventive maintenance and equipment data access objects. */
    public PreventiveMaintenanceService() {
        this(new PreventiveMaintenanceDAO(), new EquipmentDAO());
    }

    /**
     * Creates the service with injected persistence collaborators.
     *
     * @param pmDAO data access object for preventive maintenance logs
     * @param equipmentDAO data access object used to verify and update equipment schedules
     */
    public PreventiveMaintenanceService(final PreventiveMaintenanceDAO pmDAO, final EquipmentDAO equipmentDAO) {
        this.pmDAO = pmDAO;
        this.equipmentDAO = equipmentDAO;
    }

    /**
     * Retrieves all preventive maintenance logs for an administrator or the current technician's logs.
     *
     * @return logs available to the current user
     * @throws SQLException if the log query fails
     * @throws SecurityException if the current user is not an administrator or technician with a profile
     */
    public List<PreventiveMaintenanceLog> getAllLogs() throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (user.getRole() == Role.ADMIN) {
            return pmDAO.findAll();
        }
        AccessControlService.requireTechnicianWithProfile();
        return pmDAO.findByTechnicianId(user.getTechnicianId());
    }

    /**
     * Retrieves preventive maintenance logs for an equipment item.
     *
     * @param equipmentId equipment identifier
     * @return logs associated with the equipment
     * @throws SQLException if the log query fails
     * @throws SecurityException if the current user is not an administrator or technician
     */
    public List<PreventiveMaintenanceLog> getLogsForEquipment(final int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return pmDAO.findByEquipmentId(equipmentId);
    }

    /**
     * Retrieves equipment whose preventive schedule is due within the requested number of days.
     *
     * @param withinDays number of days from today to include
     * @return equipment due within the specified interval
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if the current user is not an administrator or technician
     */
    public List<Equipment> getUpcomingEquipmentMaintenance(final int withinDays) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return equipmentDAO.findWithPreventiveSchedule().stream()
                .filter(e -> e.isPreventiveDueWithin(withinDays))
                .toList();
    }

    /**
     * Retrieves equipment whose preventive schedule is overdue.
     *
     * @return overdue equipment records
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if the current user is not an administrator or technician
     */
    public List<Equipment> getOverdueEquipmentMaintenance() throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return equipmentDAO.findWithPreventiveSchedule().stream()
                .filter(Equipment::isPreventiveOverdue)
                .toList();
    }

    /**
     * Validates and creates a preventive maintenance schedule for existing equipment.
     *
     * @param log schedule details to create
     * @return the inserted preventive maintenance log
     * @throws IllegalArgumentException if the equipment, schedule date, summary, or cost is invalid
     * @throws SQLException if equipment lookup or persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public PreventiveMaintenanceLog schedulePreventiveMaintenance(final PreventiveMaintenanceLog log)
            throws SQLException {
        AccessControlService.requireAdmin();
        if (log == null || log.getEquipmentId() <= 0) {
            throw new IllegalArgumentException("Please select an equipment item to schedule.");
        }
        Equipment eq = equipmentDAO.findById(log.getEquipmentId());
        if (eq == null) {
            throw new IllegalArgumentException("Selected equipment does not exist.");
        }
        if (log.getScheduledDate() == null) {
            throw new IllegalArgumentException("Scheduled date is required.");
        }
        if (log.getSummary() == null || log.getSummary().isBlank()) {
            throw new IllegalArgumentException("Maintenance task summary is required.");
        }
        log.setStatus("Scheduled");
        log.setCompletedDate(null);
        if (log.getCost() < 0) {
            throw new IllegalArgumentException("Estimated cost cannot be negative.");
        }

        PreventiveMaintenanceLog inserted = pmDAO.insert(log);
        if (eq.getNextMaintenanceDate() == null || log.getScheduledDate().isBefore(eq.getNextMaintenanceDate())) {
            eq.setNextMaintenanceDate(log.getScheduledDate());
            equipmentDAO.update(eq);
        }
        return inserted;
    }

    /**
     * Records completion of preventive maintenance and advances the equipment schedule when configured.
     *
     * @param logId identifier of the scheduled log to complete, or {@code null} when completing an
     *              unscheduled service
     * @param equipmentId equipment identifier
     * @param technicianId technician identifier to record for an administrator
     * @param summary required summary of work performed
     * @param notes optional completion notes
     * @param cost non-negative completion cost
     * @param completedDate completion date, or {@code null} to use today
     * @throws IllegalArgumentException if the equipment, summary, cost, or completion date is invalid
     * @throws SQLException if equipment lookup or maintenance completion fails
     * @throws SecurityException if the current role cannot complete the log or a technician is not assigned
     */
    public void markPreventiveCompleted(
            final Integer logId, final int equipmentId, final Integer technicianId,
            final String summary, final String notes, final double cost, final LocalDate completedDate)
            throws SQLException {
        User current = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        Equipment eq = equipmentDAO.findById(equipmentId);
        if (eq == null) {
            throw new IllegalArgumentException("Selected equipment does not exist.");
        }
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("Service summary is required.");
        }
        if (cost < 0) {
            throw new IllegalArgumentException("Cost cannot be negative.");
        }
        LocalDate effectiveCompleted = completedDate != null ? completedDate : LocalDate.now();
        if (effectiveCompleted.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Completion date cannot be in the future.");
        }

        Integer effectiveTechId = technicianId;
        if (current.getRole() == Role.TECHNICIAN) {
            AccessControlService.requireTechnicianWithProfile();
            effectiveTechId = current.getTechnicianId();
            if (logId != null && logId > 0) {
                PreventiveMaintenanceLog target = pmDAO.findAll().stream()
                        .filter(l -> l.getId() == logId)
                        .findFirst()
                        .orElse(null);
                AccessControlService.requireCanCompletePreventive(target);
            }
        }

        LocalDate nextDate = null;
        if (eq.getMaintenanceIntervalDays() != null && eq.getMaintenanceIntervalDays() > 0) {
            nextDate = effectiveCompleted.plusDays(eq.getMaintenanceIntervalDays());
        }

        pmDAO.completePreventiveMaintenance(
                logId, equipmentId, effectiveTechId, summary, notes, cost, effectiveCompleted, nextDate);
    }

    /**
     * Deletes a preventive maintenance schedule.
     *
     * @param logId preventive maintenance log identifier
     * @return {@code true} if a schedule was deleted
     * @throws SQLException if the delete operation fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean deleteSchedule(final int logId) throws SQLException {
        AccessControlService.requireAdmin();
        return pmDAO.delete(logId);
    }
}
