package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a physical piece of institutional equipment tracked by EquipmentCare.
 */
public class Equipment {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final StringProperty name = new SimpleStringProperty(this, "name", "");
    private final StringProperty category = new SimpleStringProperty(this, "category", "");
    private final StringProperty serialNumber = new SimpleStringProperty(this, "serialNumber", "");
    private final StringProperty location = new SimpleStringProperty(this, "location", "");
    private final ObjectProperty<LocalDate> purchaseDate = new SimpleObjectProperty<>(this, "purchaseDate", null);
    private final StringProperty condition = new SimpleStringProperty(this, "condition", "Good");
    private final StringProperty status = new SimpleStringProperty(this, "status", "Operational");

    private final StringProperty description = new SimpleStringProperty(this, "description", "");
    private final StringProperty model = new SimpleStringProperty(this, "model", "");
    private final StringProperty manufacturer = new SimpleStringProperty(this, "manufacturer", "");
    private final ObjectProperty<LocalDate> warrantyExpiry = new SimpleObjectProperty<>(this, "warrantyExpiry", null);
    private final StringProperty assignedDepartment = new SimpleStringProperty(this, "assignedDepartment", "");
    private final ObjectProperty<Integer> maintenanceIntervalDays = new SimpleObjectProperty<>(this, "maintenanceIntervalDays", null);
    private final ObjectProperty<LocalDate> lastMaintenanceDate = new SimpleObjectProperty<>(this, "lastMaintenanceDate", null);
    private final ObjectProperty<LocalDate> nextMaintenanceDate = new SimpleObjectProperty<>(this, "nextMaintenanceDate", null);

    public Equipment() {
    }

    public Equipment(int id, String name, String category, String serialNumber, String location,
                     LocalDate purchaseDate, String condition, String status) {
        setId(id);
        setName(name);
        setCategory(category);
        setSerialNumber(serialNumber);
        setLocation(location);
        setPurchaseDate(purchaseDate);
        setCondition(condition);
        setStatus(status);
    }

    public Equipment(String name, String category, String serialNumber, String location,
                     LocalDate purchaseDate, String condition, String status) {
        this(0, name, category, serialNumber, location, purchaseDate, condition, status);
    }

    public int getId() {
        return id.get();
    }

    public void setId(int id) {
        this.id.set(id);
    }

    public IntegerProperty idProperty() {
        return id;
    }

    public String getName() {
        return name.get();
    }

    public void setName(String name) {
        this.name.set(name == null ? "" : name);
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getCategory() {
        return category.get();
    }

    public void setCategory(String category) {
        this.category.set(category == null ? "" : category);
    }

    public StringProperty categoryProperty() {
        return category;
    }

    public String getSerialNumber() {
        return serialNumber.get();
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber.set(serialNumber == null ? "" : serialNumber);
    }

    public StringProperty serialNumberProperty() {
        return serialNumber;
    }

    public String getLocation() {
        return location.get();
    }

    public void setLocation(String location) {
        this.location.set(location == null ? "" : location);
    }

    public StringProperty locationProperty() {
        return location;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate.get();
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate.set(purchaseDate);
    }

    public ObjectProperty<LocalDate> purchaseDateProperty() {
        return purchaseDate;
    }

    public String getCondition() {
        return condition.get();
    }

    public void setCondition(String condition) {
        this.condition.set(condition == null ? "" : condition);
    }

    public StringProperty conditionProperty() {
        return condition;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status == null ? "" : status);
    }

    public StringProperty statusProperty() {
        return status;
    }

    public String getDescription() {
        return description.get();
    }

    public void setDescription(String description) {
        this.description.set(description == null ? "" : description);
    }

    public StringProperty descriptionProperty() {
        return description;
    }

    public String getModel() {
        return model.get();
    }

    public void setModel(String model) {
        this.model.set(model == null ? "" : model);
    }

    public StringProperty modelProperty() {
        return model;
    }

    public String getManufacturer() {
        return manufacturer.get();
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer.set(manufacturer == null ? "" : manufacturer);
    }

    public StringProperty manufacturerProperty() {
        return manufacturer;
    }

    public LocalDate getWarrantyExpiry() {
        return warrantyExpiry.get();
    }

    public void setWarrantyExpiry(LocalDate warrantyExpiry) {
        this.warrantyExpiry.set(warrantyExpiry);
    }

    public ObjectProperty<LocalDate> warrantyExpiryProperty() {
        return warrantyExpiry;
    }

    public String getAssignedDepartment() {
        return assignedDepartment.get();
    }

    public void setAssignedDepartment(String assignedDepartment) {
        this.assignedDepartment.set(assignedDepartment == null ? "" : assignedDepartment);
    }

    public StringProperty assignedDepartmentProperty() {
        return assignedDepartment;
    }

    public Integer getMaintenanceIntervalDays() {
        return maintenanceIntervalDays.get();
    }

    public void setMaintenanceIntervalDays(Integer maintenanceIntervalDays) {
        this.maintenanceIntervalDays.set(maintenanceIntervalDays);
    }

    public ObjectProperty<Integer> maintenanceIntervalDaysProperty() {
        return maintenanceIntervalDays;
    }

    public LocalDate getLastMaintenanceDate() {
        return lastMaintenanceDate.get();
    }

    public void setLastMaintenanceDate(LocalDate lastMaintenanceDate) {
        this.lastMaintenanceDate.set(lastMaintenanceDate);
    }

    public ObjectProperty<LocalDate> lastMaintenanceDateProperty() {
        return lastMaintenanceDate;
    }

    public LocalDate getNextMaintenanceDate() {
        return nextMaintenanceDate.get();
    }

    public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) {
        this.nextMaintenanceDate.set(nextMaintenanceDate);
    }

    public ObjectProperty<LocalDate> nextMaintenanceDateProperty() {
        return nextMaintenanceDate;
    }

    public boolean isPreventiveOverdue() {
        LocalDate next = getNextMaintenanceDate();
        return next != null && !"Retired".equalsIgnoreCase(getStatus()) && next.isBefore(LocalDate.now());
    }

    public boolean isPreventiveDueWithin(int days) {
        LocalDate next = getNextMaintenanceDate();
        if (next == null || "Retired".equalsIgnoreCase(getStatus())) {
            return false;
        }
        LocalDate today = LocalDate.now();
        return !next.isBefore(today) && !next.isAfter(today.plusDays(days));
    }

    @Override
    public String toString() {
        return getName() + " (" + getSerialNumber() + ")";
    }
}
