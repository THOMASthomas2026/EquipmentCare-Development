package com.equipmentcare.model;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents an authenticated user account with role, profile details, photo path, and linked identities.
 */
public class User {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DISABLED = "DISABLED";

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final StringProperty fullName = new SimpleStringProperty(this, "fullName", "");
    private final StringProperty username = new SimpleStringProperty(this, "username", "");
    private final StringProperty email = new SimpleStringProperty(this, "email", "");
    private final BooleanProperty emailVerified = new SimpleBooleanProperty(this, "emailVerified", false);
    private String passwordHash = "";
    private final ObjectProperty<Role> role = new SimpleObjectProperty<>(this, "role", Role.STUDENT);
    private final StringProperty status = new SimpleStringProperty(this, "status", STATUS_ACTIVE);
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "-");
    private final StringProperty profilePhotoPath = new SimpleStringProperty(this, "profilePhotoPath", "");
    private final StringProperty googleSubject = new SimpleStringProperty(this, "googleSubject", "");
    private final StringProperty githubId = new SimpleStringProperty(this, "githubId", "");

    public User() {
    }

    public User(int id, String fullName, String username, String passwordHash,
                Role role, String status, Integer technicianId, String technicianName) {
        setId(id);
        setFullName(fullName);
        setUsername(username);
        setPasswordHash(passwordHash);
        setRole(role);
        setStatus(status);
        setTechnicianId(technicianId);
        setTechnicianName(technicianName);
    }

    public User(String fullName, String username, String passwordHash,
                Role role, String status, Integer technicianId) {
        this(0, fullName, username, passwordHash, role, status, technicianId, "-");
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

    public String getFullName() {
        return fullName.get();
    }

    public void setFullName(String fullName) {
        this.fullName.set(fullName == null ? "" : fullName);
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public String getUsername() {
        return username.get();
    }

    public void setUsername(String username) {
        this.username.set(username == null ? "" : username);
    }

    public StringProperty usernameProperty() {
        return username;
    }

    public String getEmail() {
        return email.get();
    }

    public void setEmail(String email) {
        this.email.set(email == null ? "" : email);
    }

    public StringProperty emailProperty() {
        return email;
    }

    public boolean isEmailVerified() {
        return emailVerified.get();
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified.set(emailVerified);
    }

    public BooleanProperty emailVerifiedProperty() {
        return emailVerified;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash == null ? "" : passwordHash;
    }

    public Role getRole() {
        return role.get();
    }

    public void setRole(Role role) {
        this.role.set(role);
    }

    public ObjectProperty<Role> roleProperty() {
        return role;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status == null ? STATUS_ACTIVE : status);
    }

    public StringProperty statusProperty() {
        return status;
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
        this.technicianName.set(technicianName == null || technicianName.isBlank() ? "-" : technicianName);
    }

    public StringProperty technicianNameProperty() {
        return technicianName;
    }

    public String getProfilePhotoPath() {
        return profilePhotoPath.get();
    }

    public void setProfilePhotoPath(String profilePhotoPath) {
        this.profilePhotoPath.set(profilePhotoPath == null ? "" : profilePhotoPath);
    }

    public StringProperty profilePhotoPathProperty() {
        return profilePhotoPath;
    }

    public String getGoogleSubject() {
        return googleSubject.get();
    }

    public void setGoogleSubject(String googleSubject) {
        this.googleSubject.set(googleSubject == null ? "" : googleSubject);
    }

    public StringProperty googleSubjectProperty() {
        return googleSubject;
    }

    public String getGithubId() {
        return githubId.get();
    }

    public void setGithubId(String githubId) {
        this.githubId.set(githubId == null ? "" : githubId);
    }

    public StringProperty githubIdProperty() {
        return githubId;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(getStatus());
    }

    @Override
    public String toString() {
        return getFullName() + " (" + getUsername() + " - " + getRole() + ")";
    }
}
