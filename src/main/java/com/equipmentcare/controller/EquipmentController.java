package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.PreventiveMaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for managing equipment inventory (CRUD, search, filtering, and lifecycle history).
 */
public class EquipmentController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private ComboBox<String> conditionFilterCombo;
    @FXML private Label feedbackBanner;
    @FXML private Label inventoryTitleLabel;
    @FXML private Label detailsTitleLabel;
    @FXML private Button viewHistoryBtn;
    @FXML private Button searchBtn;
    @FXML private Button resetBtn;
    @FXML private Button addBtn;
    @FXML private Button updateBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;

    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> idCol;
    @FXML private TableColumn<Equipment, String> nameCol;
    @FXML private TableColumn<Equipment, String> categoryCol;
    @FXML private TableColumn<Equipment, String> serialCol;
    @FXML private TableColumn<Equipment, String> locationCol;
    @FXML private TableColumn<Equipment, String> conditionCol;
    @FXML private TableColumn<Equipment, String> statusCol;
    @FXML private TableColumn<Equipment, LocalDate> nextPmCol;
    @FXML private TableColumn<Equipment, Void> actionsCol;

    @FXML private TextField nameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField serialNumberField;
    @FXML private TextField locationField;
    @FXML private TextField modelField;
    @FXML private TextField manufacturerField;
    @FXML private TextField departmentField;
    @FXML private DatePicker purchaseDatePicker;
    @FXML private DatePicker warrantyExpiryPicker;
    @FXML private ComboBox<String> conditionCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private TextField pmIntervalField;
    @FXML private DatePicker lastPmDatePicker;
    @FXML private DatePicker nextPmDatePicker;
    @FXML private TextArea descriptionArea;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final PreventiveMaintenanceService pmService = new PreventiveMaintenanceService();
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);

        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        nameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        categoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        serialCol.setCellValueFactory(cell -> cell.getValue().serialNumberProperty());
        locationCol.setCellValueFactory(cell -> cell.getValue().locationProperty());
        conditionCol.setCellValueFactory(cell -> cell.getValue().conditionProperty());
        conditionCol.setCellFactory(UiHelper.badgeCellFactory());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        statusCol.setCellFactory(UiHelper.badgeCellFactory());
        nextPmCol.setCellValueFactory(cell -> cell.getValue().nextMaintenanceDateProperty());
        if (actionsCol != null) {
            actionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.EYE, "View Equipment History", "table-action-btn-accent", () -> {
                            Equipment item = getTableRow() != null ? getTableRow().getItem() : null;
                            if (item != null) {
                                equipmentTable.getSelectionModel().select(item);
                                handleViewDetails();
                            }
                        });
                private final Button delBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.TRASH_2, "Delete Equipment", "table-action-btn-danger", () -> {
                            Equipment item = getTableRow() != null ? getTableRow().getItem() : null;
                            if (item != null) {
                                equipmentTable.getSelectionModel().select(item);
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

        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.MONITOR,
                "No Equipment Found", "Register an asset or adjust your search and filters."));

        applyIcons();

        List<String> categories = settingsService.getEquipmentCategories();
        categoryCombo.setItems(FXCollections.observableArrayList(categories));
        conditionCombo.setItems(FXCollections.observableArrayList("Excellent", "Good", "Fair", "Poor", "Critical"));
        statusCombo.setItems(FXCollections.observableArrayList(
                "Operational", "Under Maintenance", "Out of Service", "Retired"
        ));

        List<String> catFilterOpts = new ArrayList<>();
        catFilterOpts.add("All");
        catFilterOpts.addAll(categories);
        categoryFilterCombo.setItems(FXCollections.observableArrayList(catFilterOpts));
        categoryFilterCombo.setValue("All");

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Operational", "Under Maintenance", "Out of Service", "Retired"
        ));
        statusFilterCombo.setValue("All");

        conditionFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Excellent", "Good", "Fair", "Poor", "Critical"
        ));
        conditionFilterCombo.setValue("All");

        setDefaultComboValues();

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        searchField.setOnAction(event -> handleSearch());
        categoryFilterCombo.setOnAction(event -> handleSearch());
        statusFilterCombo.setOnAction(event -> handleSearch());
        conditionFilterCombo.setOnAction(event -> handleSearch());

        loadEquipment();
    }

    private void applyIcons() {
        IconSystem.applyToButton(viewHistoryBtn, IconSystem.Icon.HISTORY, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(searchBtn, IconSystem.Icon.SEARCH, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(resetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(addBtn, IconSystem.Icon.PLUS, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(updateBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(deleteBtn, IconSystem.Icon.TRASH_2, 15, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(clearBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToLabel(inventoryTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(detailsTitleLabel, IconSystem.Icon.LAYERS, 16, IconSystem.COLOR_SOFT_BLUE);
    }

    @FXML
    public void handleSearch() {
        UiHelper.clearBanner(feedbackBanner);
        try {
            List<Equipment> results = equipmentService.searchEquipmentFiltered(
                    searchField.getText(),
                    categoryFilterCombo.getValue(),
                    statusFilterCombo.getValue(),
                    conditionFilterCombo.getValue(),
                    null
            );
            equipmentTable.setItems(FXCollections.observableArrayList(results));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Search error: " + e.getMessage());
        }
    }

    @FXML
    public void handleClearSearch() {
        searchField.clear();
        categoryFilterCombo.setValue("All");
        statusFilterCombo.setValue("All");
        conditionFilterCombo.setValue("All");
        UiHelper.clearBanner(feedbackBanner);
        loadEquipment();
    }

    @FXML
    public void handleAdd() {
        UiHelper.clearBanner(feedbackBanner);
        try {
            Equipment equipment = buildEquipmentFromForm(0);
            equipmentService.addEquipment(equipment);
            loadEquipment();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Equipment '" + equipment.getName() + "' registered (ID #" + equipment.getId() + ").");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        UiHelper.clearBanner(feedbackBanner);
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Please select an equipment item from the table to update.");
            return;
        }

        try {
            Equipment updated = buildEquipmentFromForm(selected.getId());
            equipmentService.updateEquipment(updated);
            loadEquipment();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Equipment '" + updated.getName() + "' updated successfully.");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleDelete() {
        UiHelper.clearBanner(feedbackBanner);
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Please select an equipment item from the table to delete.");
            return;
        }

        try {
            int linkedCount = equipmentService.getLinkedRequestCount(selected.getId());
            String message = "Are you sure you want to delete '" + selected.getName()
                    + "' (Serial: " + selected.getSerialNumber() + ")?";
            if (linkedCount > 0) {
                message += "\n\nWarning: This will also delete " + linkedCount
                        + " linked maintenance request(s).";
            }

            if (!MainApp.showConfirmation("Confirm Deletion", message)) {
                return;
            }

            equipmentService.deleteEquipment(selected.getId());
            loadEquipment();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Equipment '" + selected.getName() + "' removed.");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleViewDetails() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select an equipment item to view its details and history.");
            return;
        }
        try {
            List<MaintenanceRequest> requests = maintenanceService.getRequestsForEquipment(selected.getId());
            List<MaintenanceRecord> records = maintenanceService.getRecordsForEquipment(selected.getId());
            List<PreventiveMaintenanceLog> pmLogs = pmService.getLogsForEquipment(selected.getId());

            StringBuilder sb = new StringBuilder();
            sb.append("Equipment ID: #").append(selected.getId()).append("\n");
            sb.append("Name: ").append(selected.getName()).append("\n");
            sb.append("Category: ").append(selected.getCategory()).append("\n");
            sb.append("Serial Number: ").append(selected.getSerialNumber()).append("\n");
            sb.append("Model / Manufacturer: ")
                    .append(selected.getModel().isBlank() ? "-" : selected.getModel())
                    .append(" / ")
                    .append(selected.getManufacturer().isBlank() ? "-" : selected.getManufacturer()).append("\n");
            sb.append("Location: ").append(selected.getLocation()).append("\n");
            sb.append("Department: ").append(selected.getAssignedDepartment().isBlank() ? "-" : selected.getAssignedDepartment()).append("\n");
            sb.append("Purchase Date: ").append(selected.getPurchaseDate() != null ? selected.getPurchaseDate() : "N/A").append("\n");
            sb.append("Warranty Expiry: ").append(selected.getWarrantyExpiry() != null ? selected.getWarrantyExpiry() : "N/A").append("\n");
            sb.append("Condition: ").append(selected.getCondition()).append("   |   Status: ").append(selected.getStatus()).append("\n");
            sb.append("Preventive Interval: ").append(selected.getMaintenanceIntervalDays() != null ? selected.getMaintenanceIntervalDays() + " days" : "Not set").append("\n");
            sb.append("Last / Next PM: ")
                    .append(selected.getLastMaintenanceDate() != null ? selected.getLastMaintenanceDate() : "N/A")
                    .append(" -> ")
                    .append(selected.getNextMaintenanceDate() != null ? selected.getNextMaintenanceDate() : "N/A").append("\n");
            if (!selected.getDescription().isBlank()) {
                sb.append("Description: ").append(selected.getDescription()).append("\n");
            }

            sb.append("\n--- Maintenance Requests (").append(requests.size()).append(") ---\n");
            if (requests.isEmpty()) {
                sb.append("No maintenance requests recorded.\n");
            } else {
                for (MaintenanceRequest r : requests) {
                    sb.append(String.format("#%d [%s | %s] %s - %s (%s)%n",
                            r.getId(), r.getStatus(), r.getPriority(), r.getRequestDate(),
                            r.getProblemDescription(), r.getTechnicianName()));
                }
            }

            sb.append("\n--- Repair Logs (").append(records.size()).append(") ---\n");
            if (records.isEmpty()) {
                sb.append("No repair logs recorded.\n");
            } else {
                for (MaintenanceRecord rec : records) {
                    sb.append(String.format("Log #%d (Req #%d) on %s by %s: %s (Cost: $%.2f)%n",
                            rec.getId(), rec.getRequestId(), rec.getCompletionDate(),
                            rec.getTechnicianName(), rec.getActionTaken(), rec.getCost()));
                }
            }

            sb.append("\n--- Preventive Maintenance Logs (").append(pmLogs.size()).append(") ---\n");
            if (pmLogs.isEmpty()) {
                sb.append("No preventive maintenance logs recorded.\n");
            } else {
                for (PreventiveMaintenanceLog pm : pmLogs) {
                    sb.append(String.format("PM #%d [%s] Sched: %s | Comp: %s | %s%n",
                            pm.getId(), pm.getStatus(), pm.getScheduledDate(),
                            pm.getCompletedDate() != null ? pm.getCompletedDate() : "-", pm.getSummary()));
                }
            }

            UiHelper.showDetailDialog("Equipment Lifecycle Details", selected.getName() + " (" + selected.getSerialNumber() + ")", sb.toString());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load equipment history: " + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        equipmentTable.getSelectionModel().clearSelection();
        nameField.clear();
        categoryCombo.setValue(null);
        categoryCombo.getEditor().clear();
        serialNumberField.clear();
        locationField.clear();
        modelField.clear();
        manufacturerField.clear();
        departmentField.clear();
        purchaseDatePicker.setValue(null);
        warrantyExpiryPicker.setValue(null);
        pmIntervalField.clear();
        lastPmDatePicker.setValue(null);
        nextPmDatePicker.setValue(null);
        descriptionArea.clear();
        setDefaultComboValues();
    }

    private void loadEquipment() {
        try {
            List<Equipment> list = equipmentService.searchEquipmentFiltered(
                    searchField.getText(),
                    categoryFilterCombo.getValue(),
                    statusFilterCombo.getValue(),
                    conditionFilterCombo.getValue(),
                    null
            );
            equipmentTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load equipment list: " + e.getMessage());
        }
    }

    private void populateForm(Equipment equipment) {
        nameField.setText(equipment.getName());
        categoryCombo.setValue(equipment.getCategory());
        categoryCombo.getEditor().setText(equipment.getCategory());
        serialNumberField.setText(equipment.getSerialNumber());
        locationField.setText(equipment.getLocation());
        modelField.setText(equipment.getModel());
        manufacturerField.setText(equipment.getManufacturer());
        departmentField.setText(equipment.getAssignedDepartment());
        purchaseDatePicker.setValue(equipment.getPurchaseDate());
        warrantyExpiryPicker.setValue(equipment.getWarrantyExpiry());
        conditionCombo.setValue(equipment.getCondition());
        statusCombo.setValue(equipment.getStatus());
        pmIntervalField.setText(equipment.getMaintenanceIntervalDays() != null
                ? String.valueOf(equipment.getMaintenanceIntervalDays()) : "");
        lastPmDatePicker.setValue(equipment.getLastMaintenanceDate());
        nextPmDatePicker.setValue(equipment.getNextMaintenanceDate());
        descriptionArea.setText(equipment.getDescription());
    }

    private Equipment buildEquipmentFromForm(int id) {
        String category = categoryCombo.getEditor().getText();
        if (category == null || category.isBlank()) {
            category = categoryCombo.getValue();
        }

        Integer interval = parseOptionalPositiveInt(pmIntervalField.getText(), "Preventive interval");

        Equipment eq = new Equipment(
                id,
                nameField.getText(),
                category,
                serialNumberField.getText(),
                locationField.getText(),
                purchaseDatePicker.getValue(),
                conditionCombo.getValue(),
                statusCombo.getValue()
        );
        eq.setModel(modelField.getText());
        eq.setManufacturer(manufacturerField.getText());
        eq.setAssignedDepartment(departmentField.getText());
        eq.setWarrantyExpiry(warrantyExpiryPicker.getValue());
        eq.setMaintenanceIntervalDays(interval);
        eq.setLastMaintenanceDate(lastPmDatePicker.getValue());
        eq.setNextMaintenanceDate(nextPmDatePicker.getValue());
        eq.setDescription(descriptionArea.getText());
        return eq;
    }

    private Integer parseOptionalPositiveInt(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(text.trim());
            if (val < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return val == 0 ? null : val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number of days (e.g., 90).");
        }
    }

    private void setDefaultComboValues() {
        conditionCombo.setValue("Good");
        statusCombo.setValue("Operational");
    }
}
