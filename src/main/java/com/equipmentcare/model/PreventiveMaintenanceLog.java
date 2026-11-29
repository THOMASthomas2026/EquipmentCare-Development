package com.equipmentcare.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a preventive maintenance schedule or completed preventive service log for equipment.
 */
public class PreventiveMaintenanceLog {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final IntegerProperty equipmentId = new SimpleIntegerProperty(this, "equipmentId", 0);
    private final StringProperty equipmentName = new SimpleStringProperty(this, "equipmentName", "");
    private final StringProperty equipmentLocation = new SimpleStringProperty(this, "equipmentLocation", "");
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "Unassigned");
    private final ObjectProperty<LocalDate> scheduledDate = new SimpleObjectProperty<>(this, "scheduledDate", LocalDate.now());
    private final ObjectProperty<LocalDate> completedDate = new SimpleObjectProperty<>(this, "completedDate", null);
    private final StringProperty summary = new SimpleStringProperty(this, "summary", "");
    private final StringProperty notes = new SimpleStringProperty(this, "notes", "");
    private final DoubleProperty cost = new SimpleDoubleProperty(this, "cost", 0.0);
    private final StringProperty status = new SimpleStringProperty(this, "status", "Scheduled");

    public PreventiveMaintenanceLog() {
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

    public int getEquipmentId() {
        return equipmentId.get();
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId.set(equipmentId);
    }

    public IntegerProperty equipmentIdProperty() {
        return equipmentId;
    }

    public String getEquipmentName() {
        return equipmentName.get();
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName.set(equipmentName == null ? "" : equipmentName);
    }

    public StringProperty equipmentNameProperty() {
        return equipmentName;
    }

    public String getEquipmentLocation() {
        return equipmentLocation.get();
    }

    public void setEquipmentLocation(String equipmentLocation) {
        this.equipmentLocation.set(equipmentLocation == null ? "" : equipmentLocation);
    }

    public StringProperty equipmentLocationProperty() {
        return equipmentLocation;
    }

    public Integer getTechnicianId() {
        return technicianId.get();
    }

    public void setTechnicianId(Integer technicianId) {
        this.technicianId.set(technicianId);
    }

    public ObjectProperty<Integer> technicianIdProperty() {
        return technicianId;
    }

    public String getTechnicianName() {
        return technicianName.get();
    }

    public void setTechnicianName(String technicianName) {
        this.technicianName.set(technicianName == null || technicianName.isBlank() ? "Unassigned" : technicianName);
    }

    public StringProperty technicianNameProperty() {
        return technicianName;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate.get();
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate.set(scheduledDate);
    }

    public ObjectProperty<LocalDate> scheduledDateProperty() {
        return scheduledDate;
    }

    public LocalDate getCompletedDate() {
        return completedDate.get();
    }

    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate.set(completedDate);
    }

    public ObjectProperty<LocalDate> completedDateProperty() {
        return completedDate;
    }

    public String getSummary() {
        return summary.get();
    }

    public void setSummary(String summary) {
        this.summary.set(summary == null ? "" : summary);
    }

    public StringProperty summaryProperty() {
        return summary;
    }

    public String getNotes() {
        return notes.get();
    }

    public void setNotes(String notes) {
        this.notes.set(notes == null ? "" : notes);
    }

    public StringProperty notesProperty() {
        return notes;
    }

    public double getCost() {
        return cost.get();
    }

    public void setCost(double cost) {
        this.cost.set(cost);
    }

    public DoubleProperty costProperty() {
        return cost;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status == null ? "Scheduled" : status);
    }

    public StringProperty statusProperty() {
        return status;
    }
}
