package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.util.List;

/**
 * Controller for registering, editing, monitoring workload, and managing technicians.
 */
public class TechnicianController {

    @FXML private Label feedbackBanner;
    @FXML private Label techListTitleLabel;
    @FXML private Label techDetailsTitleLabel;
    @FXML private Button viewTasksBtn;
    @FXML private Button refreshBtn;
    @FXML private Button resetBtn;
    @FXML private Button addBtn;
    @FXML private Button updateBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> availabilityFilterCombo;

    @FXML private TableView<Technician> techniciansTable;
    @FXML private TableColumn<Technician, Technician> avatarCol;
    @FXML private TableColumn<Technician, Number> idCol;
    @FXML private TableColumn<Technician, String> nameCol;
    @FXML private TableColumn<Technician, String> specializationCol;
    @FXML private TableColumn<Technician, String> phoneCol;
    @FXML private TableColumn<Technician, String> availabilityCol;
    @FXML private TableColumn<Technician, Number> activeTasksCol;
    @FXML private TableColumn<Technician, String> workloadCol;
    @FXML private TableColumn<Technician, String> accountStatusCol;
    @FXML private TableColumn<Technician, Void> actionsCol;

    @FXML private TextField fullNameField;
    @FXML private TextField specializationField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private ComboBox<String> availabilityCombo;
    @FXML private CheckBox activeCheck;

    private final TechnicianService technicianService = new TechnicianService();
    private final SettingsService settingsService = new SettingsService();
    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);

        int highLoadThreshold = settingsService.getHighWorkloadThreshold();

        avatarCol.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue()));
        avatarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Technician item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(BrandAssets.createAvatarNode(item.getFullName(), item.getProfilePhotoPath(), 26));
                }
            }
        });
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        nameCol.setCellValueFactory(cell -> cell.getValue().fullNameProperty());
        specializationCol.setCellValueFactory(cell -> cell.getValue().specializationProperty());
        phoneCol.setCellValueFactory(cell -> cell.getValue().phoneNumberProperty());
        availabilityCol.setCellValueFactory(cell -> cell.getValue().availabilityStatusProperty());
        availabilityCol.setCellFactory(UiHelper.badgeCellFactory());
        activeTasksCol.setCellValueFactory(cell -> cell.getValue().activeTaskCountProperty());
        workloadCol.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getActiveTaskCount() >= highLoadThreshold ? "High Load" : "Normal"));
        workloadCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Label pill = new Label();
            { pill.getStyleClass().add("status-pill"); }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                pill.setText(item);
                pill.getStyleClass().removeIf(c -> c.startsWith("pill-"));
                pill.getStyleClass().add("High Load".equals(item) ? "pill-red" : "pill-green");
                setGraphic(pill);
                setText(null);
            }
        });
        accountStatusCol.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().isActive() ? "ACTIVE" : "DISABLED"));
        accountStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (actionsCol != null) {
            actionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.EYE, "View Assigned Tasks", "table-action-btn-accent", () -> {
                            Technician t = getTableRow() != null ? getTableRow().getItem() : null;
                            if (t != null) {
                                techniciansTable.getSelectionModel().select(t);
                                handleViewAssignedTasks();
                            }
                        });
                private final Button delBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.TRASH_2, "Delete Technician", "table-action-btn-danger", () -> {
                            Technician t = getTableRow() != null ? getTableRow().getItem() : null;
                            if (t != null) {
                                techniciansTable.getSelectionModel().select(t);
                                handleDelete();
                            }
                        });
                private final HBox box = new HBox(5, viewBtn, delBtn);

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

        techniciansTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        techniciansTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.USERS,
                "No Technicians Found", "Add a technician or adjust the availability filter."));

        applyIcons();

        availabilityCombo.setItems(FXCollections.observableArrayList("Available", "Busy", "On Leave"));
        availabilityCombo.setValue("Available");
        activeCheck.setSelected(true);

        availabilityFilterCombo.setItems(FXCollections.observableArrayList("All", "Available", "Busy", "On Leave", "Inactive"));
        availabilityFilterCombo.setValue("All");

        techniciansTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        searchField.setOnAction(e -> loadTechnicians());
        availabilityFilterCombo.setOnAction(e -> loadTechnicians());

        loadTechnicians();
    }

    private void applyIcons() {
        IconSystem.applyToButton(viewTasksBtn, IconSystem.Icon.CLIPBOARD_LIST, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(resetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(addBtn, IconSystem.Icon.USER_PLUS, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(updateBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(deleteBtn, IconSystem.Icon.TRASH_2, 15, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(clearBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToLabel(techListTitleLabel, IconSystem.Icon.USERS, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(techDetailsTitleLabel, IconSystem.Icon.USER_CHECK, 16, IconSystem.COLOR_SOFT_BLUE);
    }

    @FXML
    public void handleRefresh() {
        UiHelper.clearBanner(feedbackBanner);
        loadTechnicians();
    }

    @FXML
    public void handleClearSearch() {
        searchField.clear();
        availabilityFilterCombo.setValue("All");
        loadTechnicians();
    }
}
