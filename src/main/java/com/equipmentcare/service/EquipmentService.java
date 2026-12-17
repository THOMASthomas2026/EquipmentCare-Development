package com.equipmentcare.service;

import com.equipmentcare.database.EquipmentDAO;
import com.equipmentcare.model.Models.Equipment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Business logic, validation, and RBAC enforcement for equipment management.
 */
public class EquipmentService {

    private final EquipmentDAO equipmentDAO;

    public EquipmentService() {
        this(new EquipmentDAO());
    }

    public EquipmentService(EquipmentDAO equipmentDAO) {
        this.equipmentDAO = equipmentDAO;
    }

    public List<Equipment> getAllEquipment() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findAll();
    }

    public List<Equipment> searchEquipment(String query) throws SQLException {
        AccessControlService.requireAuthenticated();
        if (query == null || query.isBlank()) {
            return equipmentDAO.findAll();
        }
        return equipmentDAO.search(query);
    }

    public List<Equipment> searchEquipmentFiltered(String query, String category, String status,
                                                   String condition, String location) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.searchFiltered(query, category, status, condition, location);
    }

    public List<Equipment> getEquipmentWithPreventiveSchedule() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findWithPreventiveSchedule();
    }

    public Equipment findEquipmentById(int id) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findById(id);
    }

    public Equipment addEquipment(Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        validateEquipment(equipment, false);
        normalizePreventiveDates(equipment);
        return equipmentDAO.insert(equipment);
    }

    public boolean updateEquipment(Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipment == null || equipment.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing equipment record to update.");
        }
        validateEquipment(equipment, true);
        normalizePreventiveDates(equipment);
        return equipmentDAO.update(equipment);
    }

    public boolean deleteEquipment(int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Invalid equipment ID.");
        }
        return equipmentDAO.delete(equipmentId);
    }

    public int getLinkedRequestCount(int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countRequestsForEquipment(equipmentId);
    }

    public int getTotalEquipmentCount() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countAll();
    }

    public int getEquipmentCountByStatus(String status) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countByStatus(status);
    }

    public Map<String, Integer> getEquipmentCountsByCategory() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("category");
    }

    public Map<String, Integer> getEquipmentCountsByCondition() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("condition");
    }

    public Map<String, Integer> getEquipmentCountsByStatus() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("status");
    }

    private void normalizePreventiveDates(Equipment equipment) {
        Integer interval = equipment.getMaintenanceIntervalDays();
        if (interval != null && interval > 0 && equipment.getNextMaintenanceDate() == null) {
            LocalDate base = equipment.getLastMaintenanceDate() != null
                    ? equipment.getLastMaintenanceDate()
                    : LocalDate.now();
            equipment.setNextMaintenanceDate(base.plusDays(interval));
        }
    }

    private void validateEquipment(Equipment equipment, boolean isUpdate) throws SQLException {
        if (equipment == null) {
            throw new IllegalArgumentException("Equipment details cannot be empty.");
        }
        requireNotBlank(equipment.getName(), "Equipment name is required.");
        requireNotBlank(equipment.getCategory(), "Category is required.");
        requireNotBlank(equipment.getSerialNumber(), "Serial number is required.");
        requireNotBlank(equipment.getLocation(), "Location is required.");
        requireNotBlank(equipment.getCondition(), "Condition is required.");
        requireNotBlank(equipment.getStatus(), "Status is required.");

        if (equipment.getPurchaseDate() != null && equipment.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }
        if (equipment.getPurchaseDate() != null && equipment.getWarrantyExpiry() != null
                && equipment.getWarrantyExpiry().isBefore(equipment.getPurchaseDate())) {
            throw new IllegalArgumentException("Warranty expiry date cannot be earlier than purchase date.");
        }
        if (equipment.getMaintenanceIntervalDays() != null && equipment.getMaintenanceIntervalDays() < 0) {
            throw new IllegalArgumentException("Preventive maintenance interval cannot be negative.");
        }
        if (equipment.getLastMaintenanceDate() != null && equipment.getLastMaintenanceDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Last maintenance date cannot be in the future.");
        }

        Integer excludeId = isUpdate ? equipment.getId() : null;
        if (equipmentDAO.existsBySerialNumber(equipment.getSerialNumber(), excludeId)) {
            throw new IllegalArgumentException(
                    "Serial number '" + equipment.getSerialNumber().trim() + "' is already registered.");
        }
    }

    private void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
