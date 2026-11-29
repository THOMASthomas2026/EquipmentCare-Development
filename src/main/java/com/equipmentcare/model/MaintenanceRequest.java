package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a maintenance or repair request filed for a piece of equipment.
 *
 * <p>One object of this class describes one request, from the moment it is filed (for example
 * with the status "Pending") until it is closed (resolved, cancelled, or rejected). The object
 * keeps the equipment that has the problem, the description of the fault, the priority, the
 * person who submitted the request, the technician who is assigned to it, the important dates
 * in its life, and the final resolution summary.</p>
 *
 * <p>Every field is stored as a JavaFX property (for example {@link IntegerProperty},
 * {@link StringProperty}, or {@link ObjectProperty}) instead of a plain Java value. This lets
 * JavaFX controls, such as a {@code TableView} or a form field, bind to the data and update
 * automatically when a value changes. For each field the class gives three members:</p>
 * <ul>
 *   <li>a {@code getX()} method that returns the current value,</li>
 *   <li>a {@code setX(...)} method that changes the value, and</li>
 *   <li>an {@code xProperty()} method that returns the property itself for data binding.</li>
 * </ul>
 *
 * <p><b>Fields of a request</b></p>
 * <ul>
 *   <li><b>id</b> - the unique number of the request (0 means it has not been saved yet).</li>
 *   <li><b>equipmentId, equipmentName, location</b> - the equipment with the problem and where
 *       it is.</li>
 *   <li><b>faultTitle, problemDescription</b> - a short title and a full description of the
 *       problem.</li>
 *   <li><b>priority</b> - how urgent the request is (the default is "Medium").</li>
 *   <li><b>requestDate, dueDate, assignedDate, startedDate, resolvedDate</b> - the dates of
 *       the request life cycle. Only the request date has a default value (today); the other
 *       four are empty until they are set.</li>
 *   <li><b>updatedAt</b> - a text that tells when the request was last updated.</li>
 *   <li><b>technicianId, technicianName</b> - the technician who is assigned (optional).</li>
 *   <li><b>submittedByUserId, submittedByName</b> - the user who filed the request (optional;
 *       the default name is "Admin / System").</li>
 *   <li><b>status</b> - the stage of the request (the default is "Pending").</li>
 *   <li><b>resolutionSummary</b> - a short explanation of how the problem was solved.</li>
 * </ul>
 *
 * <p><b>Null handling:</b> the text setters never store {@code null}. If {@code null} is
 * given, they store a safe replacement instead. For most text fields this is an empty string.
 * For the technician name it is "Unassigned", and for the submitter name it is
 * "Admin / System". The setters for the IDs and the dates store the value exactly as given.</p>
 */
public class MaintenanceRequest {

    /** The unique number of this request. The default value is {@code 0}. */
    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);

    /** The ID of the equipment that has the problem. The default value is {@code 0}. */
    private final IntegerProperty equipmentId = new SimpleIntegerProperty(this, "equipmentId", 0);

    /** The name of the equipment that has the problem. The default value is an empty string. */
    private final StringProperty equipmentName = new SimpleStringProperty(this, "equipmentName", "");

    /** A short title of the fault. The default value is an empty string. */
    private final StringProperty faultTitle = new SimpleStringProperty(this, "faultTitle", "");

    /** The full description of the problem. The default value is an empty string. */
    private final StringProperty problemDescription = new SimpleStringProperty(this, "problemDescription", "");

    /** The place where the equipment is found. The default value is an empty string. */
    private final StringProperty location = new SimpleStringProperty(this, "location", "");

    /** How urgent the request is. The default value is {@code "Medium"}. */
    private final StringProperty priority = new SimpleStringProperty(this, "priority", "Medium");

    /** The date when the request was filed. The default value is today's date. */
    private final ObjectProperty<LocalDate> requestDate = new SimpleObjectProperty<>(this, "requestDate", LocalDate.now());

    /**
     * The date by which the request should be finished. The default value is {@code null},
     * which means that no due date is set.
     */
    private final ObjectProperty<LocalDate> dueDate = new SimpleObjectProperty<>(this, "dueDate", null);

    /**
     * The date when a technician was assigned. The default value is {@code null}, which means
     * that the request has not been assigned yet.
     */
    private final ObjectProperty<LocalDate> assignedDate = new SimpleObjectProperty<>(this, "assignedDate", null);

    /**
     * The date when the work started. The default value is {@code null}, which means that the
     * work has not started yet.
     */
    private final ObjectProperty<LocalDate> startedDate = new SimpleObjectProperty<>(this, "startedDate", null);

    /**
     * The date when the problem was resolved. The default value is {@code null}, which means
     * that the request is not resolved yet.
     */
    private final ObjectProperty<LocalDate> resolvedDate = new SimpleObjectProperty<>(this, "resolvedDate", null);

    /** A text that tells when the request was last updated. The default value is an empty string. */
    private final StringProperty updatedAt = new SimpleStringProperty(this, "updatedAt", "");

    /**
     * The ID of the technician assigned to the request. The default value is {@code null},
     * which means that no technician is assigned yet.
     */
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);

    /** The name of the assigned technician. The default value is {@code "Unassigned"}. */
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "Unassigned");

    /**
     * The ID of the user who filed the request. The default value is {@code null}, which means
     * that the request was not filed by a known user.
     */
    private final ObjectProperty<Integer> submittedByUserId = new SimpleObjectProperty<>(this, "submittedByUserId", null);

    /** The name of the user who filed the request. The default value is {@code "Admin / System"}. */
    private final StringProperty submittedByName = new SimpleStringProperty(this, "submittedByName", "Admin / System");

    /** The current stage of the request. The default value is {@code "Pending"}. */
    private final StringProperty status = new SimpleStringProperty(this, "status", "Pending");

    /** A short explanation of how the problem was solved. The default value is an empty string. */
    private final StringProperty resolutionSummary = new SimpleStringProperty(this, "resolutionSummary", "");

    /**
     * Creates an empty maintenance request that uses the default value of every field: ID 0,
     * equipment ID 0, empty texts, priority {@code "Medium"}, request date today, no other
     * dates, no technician ({@code "Unassigned"}), submitted by {@code "Admin / System"}, and
     * status {@code "Pending"}.
     */
    public MaintenanceRequest() {
    }

    /**
     * Creates a maintenance request with the main details, including the person who filed it.
     * All values are stored through the setters, so the null handling of each setter applies.
     *
     * <p>The fault title, location, the due/assigned/started/resolved dates, the updated-at
     * text, and the resolution summary keep their default values.</p>
     *
     * @param id the unique ID of the request
     * @param equipmentId the ID of the equipment that has the problem
     * @param equipmentName the name of the equipment
     * @param problemDescription the description of the problem
     * @param priority the priority of the request (for example "Low", "Medium", or "High")
     * @param requestDate the date when the request was filed
     * @param technicianId the ID of the assigned technician, or {@code null} for nobody
     * @param technicianName the name of the assigned technician
     * @param submittedByUserId the ID of the user who filed the request, or {@code null} if
     *                          unknown
     * @param submittedByName the name of the user who filed the request
     * @param status the status of the request (for example "Pending")
     */
    public MaintenanceRequest(int id, int equipmentId, String equipmentName, String problemDescription,
                              String priority, LocalDate requestDate, Integer technicianId,
                              String technicianName, Integer submittedByUserId, String submittedByName,
                              String status) {
        setId(id);
        setEquipmentId(equipmentId);
        setEquipmentName(equipmentName);
        setProblemDescription(problemDescription);
        setPriority(priority);
        setRequestDate(requestDate);
        setTechnicianId(technicianId);
        setTechnicianName(technicianName);
        setSubmittedByUserId(submittedByUserId);
        setSubmittedByName(submittedByName);
        setStatus(status);
    }

    /**
     * Creates a maintenance request without giving the person who filed it. The request is
     * treated as filed by {@code "Admin / System"} with no user ID.
     *
     * <p>This constructor calls the longer constructor with {@code null} as the submitter ID
     * and {@code "Admin / System"} as the submitter name.</p>
     *
     * @param id the unique ID of the request
     * @param equipmentId the ID of the equipment that has the problem
     * @param equipmentName the name of the equipment
     * @param problemDescription the description of the problem
     * @param priority the priority of the request
     * @param requestDate the date when the request was filed
     * @param technicianId the ID of the assigned technician, or {@code null} for nobody
     * @param technicianName the name of the assigned technician
     * @param status the status of the request
     */
    public MaintenanceRequest(int id, int equipmentId, String equipmentName, String problemDescription,
                              String priority, LocalDate requestDate, Integer technicianId,
                              String technicianName, String status) {
        this(id, equipmentId, equipmentName, problemDescription, priority, requestDate,
                technicianId, technicianName, null, "Admin / System", status);
    }

    /**
     * Creates a new request that is not saved yet, using only the essential details.
     *
     * <p>The ID is {@code 0}, the equipment name is empty, the technician name is
     * {@code "Unassigned"}, and the request is treated as filed by {@code "Admin / System"}.
     * This is useful when the equipment name and the ID will be filled in later, for example
     * after the request is saved.</p>
     *
     * @param equipmentId the ID of the equipment that has the problem
     * @param problemDescription the description of the problem
     * @param priority the priority of the request
     * @param requestDate the date when the request was filed
     * @param technicianId the ID of the assigned technician, or {@code null} for nobody
     * @param status the status of the request
     */
    public MaintenanceRequest(int equipmentId, String problemDescription, String priority,
                              LocalDate requestDate, Integer technicianId, String status) {
        this(0, equipmentId, "", problemDescription, priority, requestDate,
                technicianId, "Unassigned", null, "Admin / System", status);
    }

    /**
     * Gets the unique ID of this request.
     *
     * @return the request ID
     */
    public int getId() {
        return id.get();
    }

    /**
     * Sets the unique ID of this request.
     *
     * @param id the new request ID
     */
    public void setId(int id) {
        this.id.set(id);
    }

    /**
     * Gets the property that holds the request ID, so it can be bound to a JavaFX control.
     *
     * @return the ID property
     */
    public IntegerProperty idProperty() {
        return id;
    }

    /**
     * Gets the ID of the equipment that has the problem.
     *
     * @return the equipment ID
     */
    public int getEquipmentId() {
        return equipmentId.get();
    }

    /**
     * Sets the ID of the equipment that has the problem.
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
     * Gets the name of the equipment that has the problem.
     *
     * @return the equipment name (never {@code null})
     */
    public String getEquipmentName() {
        return equipmentName.get();
    }

    /**
     * Sets the name of the equipment that has the problem.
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
     * Gets the short title of the fault.
     *
     * @return the fault title (never {@code null})
     */
    public String getFaultTitle() {
        return faultTitle.get();
    }

    /**
     * Sets the short title of the fault.
     *
     * @param faultTitle the new fault title; if it is {@code null}, an empty string is stored
     *                   instead
     */
    public void setFaultTitle(String faultTitle) {
        this.faultTitle.set(faultTitle == null ? "" : faultTitle);
    }

    /**
     * Gets the property that holds the fault title, so it can be bound to a JavaFX control.
     *
     * @return the fault title property
     */
    public StringProperty faultTitleProperty() {
        return faultTitle;
    }

    /**
     * Gets the full description of the problem.
     *
     * @return the problem description (never {@code null})
     */
    public String getProblemDescription() {
        return problemDescription.get();
    }

    /**
     * Sets the full description of the problem.
     *
     * @param problemDescription the new description; if it is {@code null}, an empty string
     *                           is stored instead
     */
    public void setProblemDescription(String problemDescription) {
        this.problemDescription.set(problemDescription == null ? "" : problemDescription);
    }

    /**
     * Gets the property that holds the problem description, so it can be bound to a JavaFX
     * control.
     *
     * @return the problem description property
     */
    public StringProperty problemDescriptionProperty() {
        return problemDescription;
    }

    /**
     * Gets the location of the equipment (the place where it is found).
     *
     * @return the location (never {@code null})
     */
    public String getLocation() {
        return location.get();
    }

    /**
     * Sets the location of the equipment.
     *
     * @param location the new location; if it is {@code null}, an empty string is stored
     *                 instead
     */
    public void setLocation(String location) {
        this.location.set(location == null ? "" : location);
    }

    /**
     * Gets the property that holds the location, so it can be bound to a JavaFX control.
     *
     * @return the location property
     */
    public StringProperty locationProperty() {
        return location;
    }

    /**
     * Gets the priority of this request.
     *
     * @return the priority (never {@code null})
     */
    public String getPriority() {
        return priority.get();
    }

    /**
     * Sets the priority of this request.
     *
     * @param priority the new priority; if it is {@code null}, an empty string is stored
     *                 instead (it does not go back to the default {@code "Medium"})
     */
    public void setPriority(String priority) {
        this.priority.set(priority == null ? "" : priority);
    }

    /**
     * Gets the property that holds the priority, so it can be bound to a JavaFX control.
     *
     * @return the priority property
     */
    public StringProperty priorityProperty() {
        return priority;
    }

    /**
     * Gets the date when this request was filed.
     *
     * @return the request date
     */
    public LocalDate getRequestDate() {
        return requestDate.get();
    }

    /**
     * Sets the date when this request was filed.
     *
     * @param requestDate the new request date
     */
    public void setRequestDate(LocalDate requestDate) {
        this.requestDate.set(requestDate);
    }

    /**
     * Gets the property that holds the request date, so it can be bound to a JavaFX control.
     *
     * @return the request date property
     */
    public ObjectProperty<LocalDate> requestDateProperty() {
        return requestDate;
    }

    /**
     * Gets the date by which this request should be finished.
     *
     * @return the due date, or {@code null} if no due date is set
     */
    public LocalDate getDueDate() {
        return dueDate.get();
    }

    /**
     * Sets the date by which this request should be finished.
     *
     * @param dueDate the new due date, or {@code null} to remove the due date
     */
    public void setDueDate(LocalDate dueDate) {
        this.dueDate.set(dueDate);
    }

    /**
     * Gets the property that holds the due date, so it can be bound to a JavaFX control.
     *
     * @return the due date property
     */
    public ObjectProperty<LocalDate> dueDateProperty() {
        return dueDate;
    }

    /**
     * Gets the date when a technician was assigned to this request.
     *
     * @return the assigned date, or {@code null} if the request is not assigned yet
     */
    public LocalDate getAssignedDate() {
        return assignedDate.get();
    }

    /**
     * Sets the date when a technician was assigned to this request.
     *
     * @param assignedDate the new assigned date, or {@code null} if not assigned
     */
    public void setAssignedDate(LocalDate assignedDate) {
        this.assignedDate.set(assignedDate);
    }

    /**
     * Gets the property that holds the assigned date, so it can be bound to a JavaFX control.
     *
     * @return the assigned date property
     */
    public ObjectProperty<LocalDate> assignedDateProperty() {
        return assignedDate;
    }

    /**
     * Gets the date when the work on this request started.
     *
     * @return the started date, or {@code null} if the work has not started yet
     */
    public LocalDate getStartedDate() {
        return startedDate.get();
    }

    /**
     * Sets the date when the work on this request started.
     *
     * @param startedDate the new started date, or {@code null} if the work has not started
     */
    public void setStartedDate(LocalDate startedDate) {
        this.startedDate.set(startedDate);
    }

    /**
     * Gets the property that holds the started date, so it can be bound to a JavaFX control.
     *
     * @return the started date property
     */
    public ObjectProperty<LocalDate> startedDateProperty() {
        return startedDate;
    }

    /**
     * Gets the date when the problem was resolved.
     *
     * @return the resolved date, or {@code null} if the request is not resolved yet
     */
    public LocalDate getResolvedDate() {
        return resolvedDate.get();
    }

    /**
     * Sets the date when the problem was resolved.
     *
     * @param resolvedDate the new resolved date, or {@code null} if not resolved
     */
    public void setResolvedDate(LocalDate resolvedDate) {
        this.resolvedDate.set(resolvedDate);
    }

    /**
     * Gets the property that holds the resolved date, so it can be bound to a JavaFX control.
     *
     * @return the resolved date property
     */
    public ObjectProperty<LocalDate> resolvedDateProperty() {
        return resolvedDate;
    }

    /**
     * Gets the text that tells when this request was last updated.
     *
     * @return the last update text (never {@code null})
     */
    public String getUpdatedAt() {
        return updatedAt.get();
    }

    /**
     * Sets the text that tells when this request was last updated.
     *
     * @param updatedAt the new last update text; if it is {@code null}, an empty string is
     *                  stored instead
     */
    public void setUpdatedAt(String updatedAt) {
        this.updatedAt.set(updatedAt == null ? "" : updatedAt);
    }

    /**
     * Gets the property that holds the last update text, so it can be bound to a JavaFX
     * control.
     *
     * @return the last update property
     */
    public StringProperty updatedAtProperty() {
        return updatedAt;
    }

    /**
     * Gets the ID of the technician assigned to this request.
     *
     * @return the technician ID, or {@code null} if no technician is assigned
     */
    public Integer getTechnicianId() {
        return technicianId.get();
    }

    /**
     * Sets the ID of the technician assigned to this request.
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
     * Gets the name of the technician assigned to this request.
     *
     * @return the technician name, or {@code "Unassigned"} if nobody is assigned (never
     *         {@code null})
     */
    public String getTechnicianName() {
        return technicianName.get();
    }

    /**
     * Sets the name of the technician assigned to this request.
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
     * Gets the ID of the user who filed this request.
     *
     * @return the submitter's user ID, or {@code null} if it is unknown
     */
    public Integer getSubmittedByUserId() {
        return submittedByUserId.get();
    }

    /**
     * Sets the ID of the user who filed this request.
     *
     * @param submittedByUserId the new submitter's user ID, or {@code null} if it is unknown
     */
    public void setSubmittedByUserId(Integer submittedByUserId) {
        this.submittedByUserId.set(submittedByUserId);
    }

    /**
     * Gets the property that holds the submitter's user ID, so it can be bound to a JavaFX
     * control.
     *
     * @return the submitter's user ID property
     */
    public ObjectProperty<Integer> submittedByUserIdProperty() {
        return submittedByUserId;
    }

    /**
     * Gets the name of the user who filed this request.
     *
     * @return the submitter's name, or {@code "Admin / System"} if none was given (never
     *         {@code null})
     */
    public String getSubmittedByName() {
        return submittedByName.get();
    }

    /**
     * Sets the name of the user who filed this request.
     *
     * @param submittedByName the new submitter's name; if it is {@code null} or contains only
     *                        blank characters, {@code "Admin / System"} is stored instead
     */
    public void setSubmittedByName(String submittedByName) {
        this.submittedByName.set(
                submittedByName == null || submittedByName.isBlank() ? "Admin / System" : submittedByName);
    }

    /**
     * Gets the property that holds the submitter's name, so it can be bound to a JavaFX
     * control.
     *
     * @return the submitter's name property
     */
    public StringProperty submittedByNameProperty() {
        return submittedByName;
    }

    /**
     * Gets the current status of this request (for example {@code "Pending"} or
     * {@code "Resolved"}).
     *
     * @return the status (never {@code null})
     */
    public String getStatus() {
        return status.get();
    }

    /**
     * Sets the current status of this request.
     *
     * <p>The status is used by {@link #isClosed()} to decide whether the request is finished.</p>
     *
     * @param status the new status; if it is {@code null}, an empty string is stored instead
     *               (it does not go back to the default {@code "Pending"})
     */
    public void setStatus(String status) {
        this.status.set(status == null ? "" : status);
    }

    /**
     * Gets the property that holds the status, so it can be bound to a JavaFX control.
     *
     * @return the status property
     */
    public StringProperty statusProperty() {
        return status;
    }

    /**
     * Gets the short explanation of how the problem was solved.
     *
     * @return the resolution summary (never {@code null})
     */
    public String getResolutionSummary() {
        return resolutionSummary.get();
    }

    /**
     * Sets the short explanation of how the problem was solved.
     *
     * @param resolutionSummary the new resolution summary; if it is {@code null}, an empty
     *                          string is stored instead
     */
    public void setResolutionSummary(String resolutionSummary) {
        this.resolutionSummary.set(resolutionSummary == null ? "" : resolutionSummary);
    }

    /**
     * Gets the property that holds the resolution summary, so it can be bound to a JavaFX
     * control.
     *
     * @return the resolution summary property
     */
    public StringProperty resolutionSummaryProperty() {
        return resolutionSummary;
    }

    /**
     * Checks whether this request is closed (finished and no more work is expected).
     *
     * <p>A request is closed when its status is {@code "Resolved"}, {@code "Cancelled"}, or
     * {@code "Rejected"}. The comparison ignores upper and lower case letters.</p>
     *
     * @return {@code true} if the status is Resolved, Cancelled, or Rejected; {@code false}
     *         otherwise
     */
    public boolean isClosed() {
        String s = getStatus();
        return "Resolved".equalsIgnoreCase(s)
                || "Cancelled".equalsIgnoreCase(s)
                || "Rejected".equalsIgnoreCase(s);
    }

    /**
     * Checks whether this request is overdue (late) compared with today's date.
     *
     * <p>The rules are applied in this order:</p>
     * <ol>
     *   <li>A closed request (see {@link #isClosed()}) is never overdue.</li>
     *   <li>If a due date is set, the request is overdue when the due date is before today.
     *       A request that is due today is not overdue.</li>
     *   <li>If no due date is set, the request is overdue when the request date plus the
     *       default threshold (in days) is before today. A threshold smaller than 1 is
     *       treated as 1 day.</li>
     *   <li>If there is no due date and no request date, the request is not overdue.</li>
     * </ol>
     *
     * @param defaultThresholdDays the number of days allowed after the request date when no
     *                             due date is set; values smaller than 1 are treated as 1
     * @return {@code true} if the request is not closed and is late by the rules above;
     *         {@code false} otherwise
     */
    public boolean isOverdue(int defaultThresholdDays) {
        if (isClosed()) {
            return false;
        }
        LocalDate today = LocalDate.now();
        if (getDueDate() != null) {
            return getDueDate().isBefore(today);
        }
        LocalDate req = getRequestDate();
        return req != null && req.plusDays(Math.max(1, defaultThresholdDays)).isBefore(today);
    }
}
