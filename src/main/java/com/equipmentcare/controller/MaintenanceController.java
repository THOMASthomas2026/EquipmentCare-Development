package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Controller for managing maintenance requests, technician assignment, prioritization, and repair logs.
 */
public class MaintenanceController {

    @FXML private Label feedbackBanner;
    @FXML private Label queueTitleLabel;
    @FXML private Label repairHistTitleLabel;
    @FXML private Label detailsTitleLabel;
    @FXML private Button fullDetailsBtn;
    @FXML private Button refreshBtn;
    @FXML private Button resetBtn;
    @FXML private Button createBtn;
    @FXML private Button updateBtn;
    @FXML private Button rejectBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private ComboBox<String> priorityFilterCombo;
    @FXML private CheckBox overdueOnlyCheck;

    @FXML private TableView<MaintenanceRequest> requestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> idCol;
    @FXML private TableColumn<MaintenanceRequest, String> equipmentCol;
    @FXML private TableColumn<MaintenanceRequest, String> problemCol;
    @FXML private TableColumn<MaintenanceRequest, String> priorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> dateCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> dueDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> submittedByCol;
    @FXML private TableColumn<MaintenanceRequest, String> technicianCol;
    @FXML private TableColumn<MaintenanceRequest, String> statusCol;
    @FXML private TableColumn<MaintenanceRequest, Void> actionsCol;

    @FXML private TableView<MaintenanceRecord> recordsTable;
    @FXML private TableColumn<MaintenanceRecord, Number> recIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> recTechnicianCol;
    @FXML private TableColumn<MaintenanceRecord, String> recActionCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> recDateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> recCostCol;

    @FXML private ComboBox<Equipment> equipmentCombo;
    @FXML private TextField faultTitleField;
    @FXML private TextArea problemArea;
    @FXML private TextField locationField;
    @FXML private ComboBox<String> priorityCombo;
    @FXML private DatePicker requestDatePicker;
    @FXML private DatePicker dueDatePicker;
    @FXML private ComboBox<Technician> technicianCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private TextField resolutionSummaryField;
    @FXML private TextField actionTakenField;
    @FXML private TextField repairCostField;

    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final TechnicianService technicianService = new TechnicianService();
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        configureTables();
        configureCombos();

        requestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
                loadRecordsForRequest(selected.getId());
            } else {
                recordsTable.getItems().clear();
            }
        });

        equipmentCombo.setOnAction(event -> {
            Equipment eq = equipmentCombo.getValue();
            if (eq != null && (locationField.getText() == null || locationField.getText().isBlank())) {
                locationField.setText(eq.getLocation());
            }
        });

        searchField.setOnAction(event -> loadRequests());
        statusFilterCombo.setOnAction(event -> loadRequests());
        priorityFilterCombo.setOnAction(event -> loadRequests());
        overdueOnlyCheck.setOnAction(event -> loadRequests());

        technicianCombo.setOnAction(event -> {
            if (technicianCombo.getValue() != null && "Pending".equals(statusCombo.getValue())) {
                statusCombo.setValue("Assigned");
            }
        });

        loadDropdownData();
        loadRequests();
        setDefaults();
        applyIcons();
    }

    private void applyIcons() {
        IconSystem.applyToButton(fullDetailsBtn, IconSystem.Icon.EYE, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(resetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(createBtn, IconSystem.Icon.PLUS, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(updateBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(rejectBtn, IconSystem.Icon.X_CIRCLE, 14, IconSystem.COLOR_WARNING);
        IconSystem.applyToButton(deleteBtn, IconSystem.Icon.TRASH_2, 14, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(clearBtn, IconSystem.Icon.X, 14, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(queueTitleLabel, IconSystem.Icon.WRENCH, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(repairHistTitleLabel, IconSystem.Icon.HISTORY, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(detailsTitleLabel, IconSystem.Icon.CLIPBOARD_LIST, 16, IconSystem.COLOR_ACCENT);
    }

    @FXML
    public void handleRefresh() {
        UiHelper.clearBanner(feedbackBanner);
        loadDropdownData();
        loadRequests();
    }

    @FXML
    public void handleClearSearch() {
        searchField.clear();
        statusFilterCombo.setValue("All");
        priorityFilterCombo.setValue("All");
        overdueOnlyCheck.setSelected(false);
        UiHelper.clearBanner(feedbackBanner);
        loadRequests();
    }

    @FXML
    public void handleCreate() {
        UiHelper.clearBanner(feedbackBanner);
        try {
            MaintenanceRequest request = buildRequestFromForm(0);
            maintenanceService.createRequest(request);
            saveOptionalRepairRecord(request);
            loadRequests();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Maintenance request #" + request.getId() + " created.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Please select a maintenance request from the table to update.");
            return;
        }

        try {
            MaintenanceRequest updated = buildRequestFromForm(selected.getId());
            maintenanceService.updateRequest(updated);
            saveOptionalRepairRecord(updated);
            loadRequests();
            loadRecordsForRequest(updated.getId());
            UiHelper.showSuccessBanner(feedbackBanner, "Maintenance request #" + updated.getId() + " updated.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleReject() {
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select a maintenance request to reject.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog(resolutionSummaryField.getText());
        dialog.setTitle("Reject Maintenance Request");
        dialog.setHeaderText("Reject Request #" + selected.getId() + " (" + selected.getEquipmentName() + ")");
        dialog.setContentText("Reason for rejection:");
        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }
        try {
            maintenanceService.rejectRequest(selected.getId(), result.get());
            loadRequests();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Request #" + selected.getId() + " marked as Rejected.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleViewDetails() {
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select a maintenance request to inspect full details.");
            return;
        }
        try {
            List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(selected.getId());
            StringBuilder sb = new StringBuilder();
            sb.append("Request ID: #").append(selected.getId()).append("\n");
            sb.append("Equipment: ").append(selected.getEquipmentName()).append("\n");
            sb.append("Location: ").append(selected.getLocation().isBlank() ? "-" : selected.getLocation()).append("\n");
            sb.append("Fault Title: ").append(selected.getFaultTitle().isBlank() ? "-" : selected.getFaultTitle()).append("\n");
            sb.append("Problem Description:\n").append(selected.getProblemDescription()).append("\n\n");
            sb.append("Priority: ").append(selected.getPriority()).append("   |   Status: ").append(selected.getStatus()).append("\n");
            sb.append("Submitted By: ").append(selected.getSubmittedByName()).append("\n");
            sb.append("Assigned Technician: ").append(selected.getTechnicianName()).append("\n");
            sb.append("Dates -> Requested: ").append(selected.getRequestDate())
                    .append(" | Due: ").append(selected.getDueDate() != null ? selected.getDueDate() : "-")
                    .append(" | Assigned: ").append(selected.getAssignedDate() != null ? selected.getAssignedDate() : "-")
                    .append(" | Started: ").append(selected.getStartedDate() != null ? selected.getStartedDate() : "-")
                    .append(" | Resolved: ").append(selected.getResolvedDate() != null ? selected.getResolvedDate() : "-").append("\n");
            if (!selected.getResolutionSummary().isBlank()) {
                sb.append("Resolution / Admin Note: ").append(selected.getResolutionSummary()).append("\n");
            }
            sb.append("\n--- Repair Logs (").append(records.size()).append(") ---\n");
            if (records.isEmpty()) {
                sb.append("No repair records logged yet.\n");
            } else {
                for (MaintenanceRecord rec : records) {
                    sb.append(String.format("Log #%d (%s by %s, Cost: $%.2f)%n",
                            rec.getId(), rec.getCompletionDate(), rec.getTechnicianName(), rec.getCost()));
                    if (!rec.getInspectionFindings().isBlank()) {
                        sb.append("  Findings: ").append(rec.getInspectionFindings()).append("\n");
                    }
                    if (!rec.getFaultDiagnosis().isBlank()) {
                        sb.append("  Diagnosis: ").append(rec.getFaultDiagnosis()).append("\n");
                    }
                    sb.append("  Work Performed: ").append(rec.getActionTaken()).append("\n");
                    if (!rec.getPartsUsed().isBlank()) {
                        sb.append("  Parts Used: ").append(rec.getPartsUsed()).append("\n");
                    }
                }
            }
            UiHelper.showDetailDialog("Maintenance Request Details", "Request #" + selected.getId() + " â€” " + selected.getEquipmentName(), sb.toString());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load details: " + e.getMessage());
        }
    }

    @FXML
    public void handleDelete() {
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Please select a maintenance request from the table to delete.");
            return;
        }

        if (!MainApp.showConfirmation("Confirm Deletion",
                "Delete maintenance request #" + selected.getId() + " for '" + selected.getEquipmentName() + "'?")) {
            return;
        }

        try {
            maintenanceService.deleteRequest(selected.getId());
            loadRequests();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Request #" + selected.getId() + " deleted.");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        requestsTable.getSelectionModel().clearSelection();
        recordsTable.getItems().clear();
        equipmentCombo.setValue(null);
        faultTitleField.clear();
        problemArea.clear();
        locationField.clear();
        dueDatePicker.setValue(null);
        technicianCombo.setValue(null);
        resolutionSummaryField.clear();
        actionTakenField.clear();
        repairCostField.clear();
        setDefaults();
    }
}
