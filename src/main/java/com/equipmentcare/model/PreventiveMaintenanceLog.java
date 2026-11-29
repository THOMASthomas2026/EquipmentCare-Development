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
 *
 * <p>One object of this class describes one preventive maintenance job. The job starts as a
 * planned (scheduled) entry and can later become a completed service record by setting the
 * completed date, the cost, the notes, and the status.</p>
 *
 * <p>Every field is stored as a JavaFX property (for example {@link IntegerProperty} or
 * {@link StringProperty}) instead of a plain Java value. This lets JavaFX controls, such as a
 * {@code TableView} or a form field, bind to the data and update automatically when a value
 * changes. For each field the class gives three members:</p>
 * <ul>
 *   <li>a {@code getX()} method that returns the current value,</li>
 *   <li>a {@code setX(...)} method that changes the value, and</li>
 *   <li>an {@code xProperty()} method that returns the property itself for data binding.</li>
 * </ul>
 *
 * <p><b>Fields of a log</b></p>
 * <ul>
 *   <li><b>id</b> - the unique number of this log (0 means it has not been saved yet).</li>
 *   <li><b>equipmentId, equipmentName, equipmentLocation</b> - which equipment the job is for
 *       and where it is.</li>
 *   <li><b>technicianId, technicianName</b> - who is assigned to do the job (optional).</li>
 *   <li><b>scheduledDate, completedDate</b> - when the job is planned and when it was
 *       finished (the completed date is empty until the job is done).</li>
 *   <li><b>summary, notes</b> - a short description of the job and extra comments.</li>
 *   <li><b>cost</b> - the money spent on the job.</li>
 *   <li><b>status</b> - the stage of the job, for example "Scheduled".</li>
 * </ul>
 *
 * <p><b>Null handling:</b> the text setters never store {@code null}. If {@code null} is
 * given, they store a safe default instead (an empty string, "Unassigned", or "Scheduled").
 * The setters for the IDs, the dates, and the cost store the value exactly as given.</p>
 */
public class PreventiveMaintenanceLog {

    /** The unique number of this log. The default value is {@code 0}. */
    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);

    /** The ID of the equipment that this job belongs to. The default value is {@code 0}. */
    private final IntegerProperty equipmentId = new SimpleIntegerProperty(this, "equipmentId", 0);

    /** The name of the equipment that this job belongs to. The default value is an empty string. */
    private final StringProperty equipmentName = new SimpleStringProperty(this, "equipmentName", "");

    /** The place where the equipment is found. The default value is an empty string. */
    private final StringProperty equipmentLocation = new SimpleStringProperty(this, "equipmentLocation", "");

    /**
     * The ID of the technician assigned to the job. The default value is {@code null}, which
     * means that no technician is assigned yet.
     */
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);

    /** The name of the assigned technician. The default value is {@code "Unassigned"}. */
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "Unassigned");

    /** The date when the job is planned. The default value is today's date. */
    private final ObjectProperty<LocalDate> scheduledDate = new SimpleObjectProperty<>(this, "scheduledDate", LocalDate.now());

    /**
     * The date when the job was finished. The default value is {@code null}, which means that
     * the job is not completed yet.
     */
    private final ObjectProperty<LocalDate> completedDate = new SimpleObjectProperty<>(this, "completedDate", null);

    /** A short description of the maintenance job. The default value is an empty string. */
    private final StringProperty summary = new SimpleStringProperty(this, "summary", "");

    /** Extra comments about the job or the result. The default value is an empty string. */
    private final StringProperty notes = new SimpleStringProperty(this, "notes", "");

    /** The cost of the job. The default value is {@code 0.0}. */
    private final DoubleProperty cost = new SimpleDoubleProperty(this, "cost", 0.0);

    /** The current stage of the job. The default value is {@code "Scheduled"}. */
    private final StringProperty status = new SimpleStringProperty(this, "status", "Scheduled");

    /**
     * Creates an empty preventive maintenance log that uses the default value of every field:
     * ID 0, equipment ID 0, empty equipment name and location, no technician
     * ({@code "Unassigned"}), scheduled for today, not completed, empty summary and notes, cost
     * 0.0, and status {@code "Scheduled"}.
     */
    public PreventiveMaintenanceLog() {
    }

    /**
     * Gets the unique ID of this log.
     *
     * @return the log ID
     */
    public int getId() {
        return id.get();
    }

    /**
     * Sets the unique ID of this log.
     *
     * @param id the new log ID
     */
    public void setId(int id) {
        this.id.set(id);
    }

    /**
     * Gets the property that holds the log ID, so it can be bound to a JavaFX control.
     *
     * @return the ID property
     */
    public IntegerProperty idProperty() {
        return id;
    }

    /**
     * Gets the ID of the equipment that this log belongs to.
     *
     * @return the equipment ID
     */
    public int getEquipmentId() {
        return equipmentId.get();
    }

    /**
     * Sets the ID of the equipment that this log belongs to.
     *
     * @param equipmentId the new equipment ID
     */
    public void setEquipmentId(int equipmentId) {
        this.equipmentId.set(equipmentId);
    }

    /**
     * Gets the property that holds the equipment ID, so it can be bound to a JavaFX control.
     *
     * @return the equipment ID property
     */
    public IntegerProperty equipmentIdProperty() {
        return equipmentId;
    }

    /**
     * Gets the name of the equipment that this log belongs to.
     *
     * @return the equipment name (never {@code null})
     */
    public String getEquipmentName() {
        return equipmentName.get();
    }

    /**
     * Sets the name of the equipment that this log belongs to.
     *
     * @param equipmentName the new equipment name; if it is {@code null}, an empty string is
     *                      stored instead
     */
    public void setEquipmentName(String equipmentName) {
        this.equipmentName.set(equipmentName == null ? "" : equipmentName);
    }

    /**
     * Gets the property that holds the equipment name, so it can be bound to a JavaFX control.
     *
     * @return the equipment name property
     */
    public StringProperty equipmentNameProperty() {
        return equipmentName;
    }

    /**
     * Gets the location of the equipment (the place where it is found).
     *
     * @return the equipment location (never {@code null})
     */
    public String getEquipmentLocation() {
        return equipmentLocation.get();
    }

    /**
     * Sets the location of the equipment.
     *
     * @param equipmentLocation the new equipment location; if it is {@code null}, an empty
     *                          string is stored instead
     */
    public void setEquipmentLocation(String equipmentLocation) {
        this.equipmentLocation.set(equipmentLocation == null ? "" : equipmentLocation);
    }

    /**
     * Gets the property that holds the equipment location, so it can be bound to a JavaFX
     * control.
     *
     * @return the equipment location property
     */
    public StringProperty equipmentLocationProperty() {
        return equipmentLocation;
    }

    /**
     * Gets the ID of the technician assigned to this job.
     *
     * @return the technician ID, or {@code null} if no technician is assigned
     */
    public Integer getTechnicianId() {
        return technicianId.get();
    }

    /**
     * Sets the ID of the technician assigned to this job.
     *
     * @param technicianId the new technician ID, or {@code null} to remove the assignment
     */
    public void setTechnicianId(Integer technicianId) {
        this.technicianId.set(technicianId);
    }

    /**
     * Gets the property that holds the technician ID, so it can be bound to a JavaFX control.
     *
     * @return the technician ID property
     */
    public ObjectProperty<Integer> technicianIdProperty() {
        return technicianId;
    }

    /**
     * Gets the name of the technician assigned to this job.
     *
     * @return the technician name, or {@code "Unassigned"} if nobody is assigned (never
     *         {@code null})
     */
    public String getTechnicianName() {
        return technicianName.get();
    }

    /**
     * Sets the name of the technician assigned to this job.
     *
     * @param technicianName the new technician name; if it is {@code null} or contains only
     *                       blank characters, {@code "Unassigned"} is stored instead
     */
    public void setTechnicianName(String technicianName) {
        this.technicianName.set(technicianName == null || technicianName.isBlank() ? "Unassigned" : technicianName);
    }

    /**
     * Gets the property that holds the technician name, so it can be bound to a JavaFX control.
     *
     * @return the technician name property
     */
    public StringProperty technicianNameProperty() {
        return technicianName;
    }

    /**
     * Gets the date when this job is planned.
     *
     * @return the scheduled date
     */
    public LocalDate getScheduledDate() {
        return scheduledDate.get();
    }

    /**
     * Sets the date when this job is planned.
     *
     * @param scheduledDate the new scheduled date
     */
    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate.set(scheduledDate);
    }

    /**
     * Gets the property that holds the scheduled date, so it can be bound to a JavaFX control.
     *
     * @return the scheduled date property
     */
    public ObjectProperty<LocalDate> scheduledDateProperty() {
        return scheduledDate;
    }

    /**
     * Gets the date when this job was finished.
     *
     * @return the completed date, or {@code null} if the job is not completed yet
     */
    public LocalDate getCompletedDate() {
        return completedDate.get();
    }

    /**
     * Sets the date when this job was finished.
     *
     * @param completedDate the new completed date, or {@code null} if the job is not completed
     */
    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate.set(completedDate);
    }

    /**
     * Gets the property that holds the completed date, so it can be bound to a JavaFX control.
     *
     * @return the completed date property
     */
    public ObjectProperty<LocalDate> completedDateProperty() {
        return completedDate;
    }

    /**
     * Gets the short description of this maintenance job.
     *
     * @return the summary (never {@code null})
     */
    public String getSummary() {
        return summary.get();
    }

    /**
     * Sets the short description of this maintenance job.
     *
     * @param summary the new summary; if it is {@code null}, an empty string is stored instead
     */
    public void setSummary(String summary) {
        this.summary.set(summary == null ? "" : summary);
    }

    /**
     * Gets the property that holds the summary, so it can be bound to a JavaFX control.
     *
     * @return the summary property
     */
    public StringProperty summaryProperty() {
        return summary;
    }

    /**
     * Gets the extra notes about this job.
     *
     * @return the notes (never {@code null})
     */
    public String getNotes() {
        return notes.get();
    }

    /**
     * Sets the extra notes about this job.
     *
     * @param notes the new notes; if it is {@code null}, an empty string is stored instead
     */
    public void setNotes(String notes) {
        this.notes.set(notes == null ? "" : notes);
    }

    /**
     * Gets the property that holds the notes, so it can be bound to a JavaFX control.
     *
     * @return the notes property
     */
    public StringProperty notesProperty() {
        return notes;
    }

    /**
     * Gets the cost of this job.
     *
     * @return the cost
     */
    public double getCost() {
        return cost.get();
    }

    /**
     * Sets the cost of this job.
     *
     * @param cost the new cost
     */
    public void setCost(double cost) {
        this.cost.set(cost);
    }

    /**
     * Gets the property that holds the cost, so it can be bound to a JavaFX control.
     *
     * @return the cost property
     */
    public DoubleProperty costProperty() {
        return cost;
    }

    /**
     * Gets the current status of this job (for example {@code "Scheduled"}).
     *
     * @return the status (never {@code null})
     */
    public String getStatus() {
        return status.get();
    }

    /**
     * Sets the current status of this job.
     *
     * @param status the new status; if it is {@code null}, {@code "Scheduled"} is stored
     *               instead
     */
    public void setStatus(String status) {
        this.status.set(status == null ? "Scheduled" : status);
    }

    /**
     * Gets the property that holds the status, so it can be bound to a JavaFX control.
     *
     * @return the status property
     */
    public StringProperty statusProperty() {
        return status;
    }
}
