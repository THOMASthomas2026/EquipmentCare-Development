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

    public PreventiveMaintenanceService() {
        this(new PreventiveMaintenanceDAO(), new EquipmentDAO());
    }

    public PreventiveMaintenanceService(PreventiveMaintenanceDAO pmDAO, EquipmentDAO equipmentDAO) {
        this.pmDAO = pmDAO;
        this.equipmentDAO = equipmentDAO;
    }

    public List<PreventiveMaintenanceLog> getAllLogs() throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (user.getRole() == Role.ADMIN) {
            return pmDAO.findAll();
        }
        AccessControlService.requireTechnicianWithProfile();
        return pmDAO.findByTechnicianId(user.getTechnicianId());
    }

    public List<PreventiveMaintenanceLog> getLogsForEquipment(int equipmentId) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return pmDAO.findByEquipmentId(equipmentId);
    }

    public List<Equipment> getUpcomingEquipmentMaintenance(int withinDays) throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return equipmentDAO.findWithPreventiveSchedule().stream()
                .filter(e -> e.isPreventiveDueWithin(withinDays))
                .toList();
    }

    public List<Equipment> getOverdueEquipmentMaintenance() throws SQLException {
        AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        return equipmentDAO.findWithPreventiveSchedule().stream()
                .filter(Equipment::isPreventiveOverdue)
                .toList();
    }

    public PreventiveMaintenanceLog schedulePreventiveMaintenance(PreventiveMaintenanceLog log) throws SQLException {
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

    public void markPreventiveCompleted(Integer logId, int equipmentId, Integer technicianId,
                                        String summary, String notes, double cost,
                                        LocalDate completedDate) throws SQLException {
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

    public boolean deleteSchedule(int logId) throws SQLException {
        AccessControlService.requireAdmin();
        return pmDAO.delete(logId);
    }
}
