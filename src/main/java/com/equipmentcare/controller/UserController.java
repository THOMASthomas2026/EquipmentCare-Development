package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Administrator controller for managing user accounts, roles, avatars, password resets, and active/disabled states.
 */
public class UserController {

    @FXML private Label feedbackBanner;
    @FXML private Label accountsTitleLabel;
    @FXML private Label accountDetailsTitleLabel;
    @FXML private Button refreshBtn;
    @FXML private Button resetBtn;
    @FXML private Button addBtn;
    @FXML private Button updateBtn;
    @FXML private Button resetPwdBtn;
    @FXML private Button toggleStatusBtn;
    @FXML private Button clearBtn;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, User> avatarCol;
    @FXML private TableColumn<User, Number> idCol;
    @FXML private TableColumn<User, String> fullNameCol;
    @FXML private TableColumn<User, String> usernameCol;
    @FXML private TableColumn<User, String> emailCol;
    @FXML private TableColumn<User, String> roleCol;
    @FXML private TableColumn<User, String> technicianCol;
    @FXML private TableColumn<User, String> statusCol;
    @FXML private TableColumn<User, Void> actionsCol;

    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private ComboBox<Technician> technicianCombo;
    @FXML private ComboBox<String> statusCombo;

    private final UserService userService = new UserService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);

        avatarCol.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue()));
        avatarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(BrandAssets.createAvatarNode(item.getFullName(), item.getProfilePhotoPath(), 26));
                }
            }
        });
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        fullNameCol.setCellValueFactory(cell -> cell.getValue().fullNameProperty());
        usernameCol.setCellValueFactory(cell -> cell.getValue().usernameProperty());
        emailCol.setCellValueFactory(cell -> cell.getValue().emailProperty());
        roleCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRole().name()));
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        statusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (actionsCol != null) {
            actionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button keyBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.KEY, "Reset Password", "table-action-btn-accent", () -> {
                            User u = getTableRow() != null ? getTableRow().getItem() : null;
                            if (u != null) {
                                usersTable.getSelectionModel().select(u);
                                handleResetPassword();
                            }
                        });
                private final Button toggleBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.SHIELD, "Enable / Disable Account", "table-action-btn-danger", () -> {
                            User u = getTableRow() != null ? getTableRow().getItem() : null;
                            if (u != null) {
                                usersTable.getSelectionModel().select(u);
                                handleToggleStatus();
                            }
                        });
                private final HBox box = new HBox(5, keyBtn, toggleBtn);

                {
                    box.setAlignment(Pos.CENTER);
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null ? null : box);
                }
            });
        }

        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        usersTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.USER_COG,
                "No User Accounts Found", "Create an account or adjust role/status filters."));

        applyIcons();

        roleFilterCombo.setItems(FXCollections.observableArrayList("All", "ADMIN", "TECHNICIAN", "STUDENT"));
        roleFilterCombo.setValue("All");
        statusFilterCombo.setItems(FXCollections.observableArrayList("All", User.STATUS_ACTIVE, User.STATUS_DISABLED));
        statusFilterCombo.setValue("All");

        roleCombo.setItems(FXCollections.observableArrayList(Role.ADMIN, Role.TECHNICIAN, Role.STUDENT));
        roleCombo.setValue(Role.STUDENT);
        statusCombo.setItems(FXCollections.observableArrayList(User.STATUS_ACTIVE, User.STATUS_DISABLED));
        statusCombo.setValue(User.STATUS_ACTIVE);

        technicianCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Technician tech) {
                return tech == null ? "None" : tech.getFullName() + " (" + tech.getSpecialization() + ")";
            }

            @Override
            public Technician fromString(String s) {
                return null;
            }
        });

        roleCombo.setOnAction(event -> updateTechnicianComboAvailability());
        searchField.setOnAction(e -> loadUsers());
        roleFilterCombo.setOnAction(e -> loadUsers());
        statusFilterCombo.setOnAction(e -> loadUsers());

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        loadTechnicians();
        loadUsers();
        updateTechnicianComboAvailability();
    }

    private void applyIcons() {
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(resetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(addBtn, IconSystem.Icon.USER_PLUS, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(updateBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(resetPwdBtn, IconSystem.Icon.KEY, 14, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(toggleStatusBtn, IconSystem.Icon.SHIELD, 14, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(clearBtn, IconSystem.Icon.X, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToLabel(accountsTitleLabel, IconSystem.Icon.USER_COG, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(accountDetailsTitleLabel, IconSystem.Icon.USER, 16, IconSystem.COLOR_SOFT_BLUE);
    }

    @FXML
    public void handleRefresh() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        loadTechnicians();
        loadUsers();
    }

    @FXML
    public void handleClearSearch() {
        searchField.clear();
        roleFilterCombo.setValue("All");
        statusFilterCombo.setValue("All");
        loadUsers();
    }
}
