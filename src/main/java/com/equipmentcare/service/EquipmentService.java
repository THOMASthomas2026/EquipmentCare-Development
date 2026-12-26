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

    /** Creates the service with the standard equipment data access object. */
    public EquipmentService() {
        this(new EquipmentDAO());
    }

    /**
     * Creates the service with an injected data access object.
     *
     * @param equipmentDAO data access object used for equipment persistence
     */
    public EquipmentService(final EquipmentDAO equipmentDAO) {
        this.equipmentDAO = equipmentDAO;
    }

    /**
     * Retrieves every equipment record for an authenticated user.
     *
     * @return all equipment records
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if no active user is authenticated
     */
    public List<Equipment> getAllEquipment() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findAll();
    }

    /**
     * Searches equipment by its supported text fields, returning all records for a blank query.
     *
     * @param query text to search for, or blank to retrieve every record
     * @return matching equipment records
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if no active user is authenticated
     */
    public List<Equipment> searchEquipment(final String query) throws SQLException {
        AccessControlService.requireAuthenticated();
        if (query == null || query.isBlank()) {
            return equipmentDAO.findAll();
        }
        return equipmentDAO.search(query);
    }

    /**
     * Searches equipment using text, category, status, condition, and location filters.
     *
     * @param query free-text query, if supplied
     * @param category category filter, if supplied
     * @param status status filter, if supplied
     * @param condition condition filter, if supplied
     * @param location location filter, if supplied
     * @return records matching the supplied filters
     * @throws SQLException if the filtered query fails
     * @throws SecurityException if no active user is authenticated
     */
    public List<Equipment> searchEquipmentFiltered(
            final String query, final String category, final String status,
            final String condition, final String location) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.searchFiltered(query, category, status, condition, location);
    }

    /**
     * Retrieves equipment that has a preventive maintenance schedule.
     *
     * @return scheduled equipment records
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if no active user is authenticated
     */
    public List<Equipment> getEquipmentWithPreventiveSchedule() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findWithPreventiveSchedule();
    }

    /**
     * Finds an equipment record by its identifier.
     *
     * @param id equipment identifier
     * @return the matching equipment, or {@code null} if none exists
     * @throws SQLException if the equipment query fails
     * @throws SecurityException if no active user is authenticated
     */
    public Equipment findEquipmentById(final int id) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findById(id);
    }

    /**
     * Validates and stores a new equipment record.
     *
     * @param equipment equipment details to add
     * @return the inserted equipment record
     * @throws IllegalArgumentException if the details are invalid or the serial number is duplicated
     * @throws SQLException if validation or persistence requires a failing database operation
     * @throws SecurityException if the current user is not an administrator
     */
    public Equipment addEquipment(final Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        validateEquipment(equipment, false);
        normalizePreventiveDates(equipment);
        return equipmentDAO.insert(equipment);
    }

    /**
     * Validates and stores changes to an existing equipment record.
     *
     * @param equipment updated equipment details, including a positive record identifier
     * @return {@code true} if the record was updated; {@code false} if it was not found
     * @throws IllegalArgumentException if the record identifier or details are invalid
     * @throws SQLException if validation or persistence requires a failing database operation
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean updateEquipment(final Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipment == null || equipment.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing equipment record to update.");
        }
        validateEquipment(equipment, true);
        normalizePreventiveDates(equipment);
        return equipmentDAO.update(equipment);
    }

    /**
     * Deletes an equipment record by its identifier.
     *
     * @param equipmentId positive equipment identifier
     * @return {@code true} if a record was deleted
     * @throws IllegalArgumentException if the identifier is not positive
     * @throws SQLException if the delete operation fails
     * @throws SecurityException if the current user is not an administrator
     */
    public boolean deleteEquipment(final int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Invalid equipment ID.");
        }
        return equipmentDAO.delete(equipmentId);
    }

    /**
     * Counts maintenance requests linked to an equipment record.
     *
     * @param equipmentId equipment identifier
     * @return the number of linked requests
     * @throws SQLException if the count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public int getLinkedRequestCount(final int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countRequestsForEquipment(equipmentId);
    }

    /**
     * Counts all equipment records.
     *
     * @return the total equipment count
     * @throws SQLException if the count query fails
     * @throws SecurityException if no active user is authenticated
     */
    public int getTotalEquipmentCount() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countAll();
    }

    /**
     * Counts equipment records with the specified status.
     *
     * @param status status to count
     * @return the number of records with that status
     * @throws SQLException if the count query fails
     * @throws SecurityException if no active user is authenticated
     */
    public int getEquipmentCountByStatus(final String status) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countByStatus(status);
    }

    /**
     * Counts equipment records grouped by category.
     *
     * @return counts keyed by category
     * @throws SQLException if the grouped count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public Map<String, Integer> getEquipmentCountsByCategory() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("category");
    }

    /**
     * Counts equipment records grouped by condition.
     *
     * @return counts keyed by condition
     * @throws SQLException if the grouped count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public Map<String, Integer> getEquipmentCountsByCondition() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("condition");
    }

    /**
     * Counts equipment records grouped by status.
     *
     * @return counts keyed by status
     * @throws SQLException if the grouped count query fails
     * @throws SecurityException if the current user is not an administrator
     */
    public Map<String, Integer> getEquipmentCountsByStatus() throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countGroupedByColumn("status");
    }

    private void normalizePreventiveDates(final Equipment equipment) {
        Integer interval = equipment.getMaintenanceIntervalDays();
        if (interval != null && interval > 0 && equipment.getNextMaintenanceDate() == null) {
            LocalDate base = equipment.getLastMaintenanceDate() != null
                    ? equipment.getLastMaintenanceDate()
                    : LocalDate.now();
            equipment.setNextMaintenanceDate(base.plusDays(interval));
        }
    }

    private void validateEquipment(final Equipment equipment, final boolean isUpdate) throws SQLException {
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

    private void requireNotBlank(final String value, final String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
