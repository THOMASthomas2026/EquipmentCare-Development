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
import java.util.Locale;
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
            UiHelper.showDetailDialog("Maintenance Request Details", "Request #" + selected.getId() + " — " + selected.getEquipmentName(), sb.toString());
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

    private void configureTables() {
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        equipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        problemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        priorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        priorityCol.setCellFactory(UiHelper.badgeCellFactory());
        dateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        dueDateCol.setCellValueFactory(cell -> cell.getValue().dueDateProperty());
        submittedByCol.setCellValueFactory(cell -> cell.getValue().submittedByNameProperty());
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        statusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (actionsCol != null) {
            actionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.EYE, "View Full Details", "table-action-btn-accent", () -> {
                            MaintenanceRequest req = getTableRow() != null ? getTableRow().getItem() : null;
                            if (req != null) {
                                requestsTable.getSelectionModel().select(req);
                                handleViewDetails();
                            }
                        });
                private final Button delBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.TRASH_2, "Delete Request", "table-action-btn-danger", () -> {
                            MaintenanceRequest req = getTableRow() != null ? getTableRow().getItem() : null;
                            if (req != null) {
                                requestsTable.getSelectionModel().select(req);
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

        requestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        requestsTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.WRENCH,
                "No Requests Match Filter", "Adjust status/priority filters or log a new maintenance request."));

        recIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        recTechnicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        recActionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        recDateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        recCostCol.setCellValueFactory(cell -> cell.getValue().costProperty());

        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recordsTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.HISTORY,
                "No Request Selected", "Select a request above to view its repair records."));
    }

    private void configureCombos() {
        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Pending", "Assigned", "In Progress", "Resolved", "Rejected", "Cancelled"
        ));
        statusFilterCombo.setValue("All");

        priorityFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Low", "Medium", "High", "Critical"
        ));
        priorityFilterCombo.setValue("All");

        priorityCombo.setItems(FXCollections.observableArrayList("Low", "Medium", "High", "Critical"));
        statusCombo.setItems(FXCollections.observableArrayList(
                "Pending", "Assigned", "In Progress", "Resolved", "Rejected", "Cancelled"
        ));

        equipmentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Equipment eq) {
                return eq == null ? "" : eq.getName() + " (" + eq.getSerialNumber() + ")";
            }

            @Override
            public Equipment fromString(String string) {
                return null;
            }
        });

        technicianCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Technician tech) {
                return tech == null ? "Unassigned" : tech.getFullName()
                        + " [" + tech.getAvailabilityStatus() + " • " + tech.getActiveTaskCount() + " active]";
            }

            @Override
            public Technician fromString(String string) {
                return null;
            }
        });
    }

    private void loadDropdownData() {
        try {
            List<Equipment> equipmentList = equipmentService.getAllEquipment();
            equipmentCombo.setItems(FXCollections.observableArrayList(equipmentList));

            List<Technician> techOptions = new ArrayList<>();
            techOptions.add(null);
            techOptions.addAll(technicianService.getAllTechnicians().stream().filter(Technician::isActive).toList());
            technicianCombo.setItems(FXCollections.observableArrayList(techOptions));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load equipment or technicians: " + e.getMessage());
        }
    }

    private void loadRequests() {
        try {
            String statusFilter = statusFilterCombo.getValue();
            String priorityFilter = priorityFilterCombo.getValue();
            String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
            boolean overdueOnly = overdueOnlyCheck.isSelected();
            int overdueDays = settingsService.getOverdueDaysThreshold();

            List<MaintenanceRequest> list = maintenanceService.getRequestsByStatus(statusFilter).stream()
                    .filter(r -> priorityFilter == null || "All".equals(priorityFilter)
                            || priorityFilter.equalsIgnoreCase(r.getPriority()))
                    .filter(r -> !overdueOnly || r.isOverdue(overdueDays))
                    .filter(r -> query.isEmpty()
                            || String.valueOf(r.getId()).contains(query)
                            || safeLower(r.getEquipmentName()).contains(query)
                            || safeLower(r.getFaultTitle()).contains(query)
                            || safeLower(r.getProblemDescription()).contains(query)
                            || safeLower(r.getTechnicianName()).contains(query)
                            || safeLower(r.getSubmittedByName()).contains(query))
                    .toList();
            requestsTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load maintenance requests: " + e.getMessage());
        }
    }

    private void loadRecordsForRequest(int requestId) {
        try {
            List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(requestId);
            recordsTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load repair records: " + e.getMessage());
        }
    }

    private void populateForm(MaintenanceRequest request) {
        equipmentCombo.getItems().stream()
                .filter(eq -> eq.getId() == request.getEquipmentId())
                .findFirst()
                .ifPresent(equipmentCombo::setValue);

        faultTitleField.setText(request.getFaultTitle());
        problemArea.setText(request.getProblemDescription());
        locationField.setText(request.getLocation());
        priorityCombo.setValue(request.getPriority());
        requestDatePicker.setValue(request.getRequestDate());
        dueDatePicker.setValue(request.getDueDate());

        if (request.getTechnicianId() == null) {
            technicianCombo.setValue(null);
        } else {
            technicianCombo.getItems().stream()
                    .filter(t -> t != null && t.getId() == request.getTechnicianId())
                    .findFirst()
                    .ifPresentOrElse(technicianCombo::setValue, () -> technicianCombo.setValue(null));
        }

        statusCombo.setValue(request.getStatus());
        resolutionSummaryField.setText(request.getResolutionSummary());
        actionTakenField.clear();
        repairCostField.clear();
    }

    private MaintenanceRequest buildRequestFromForm(int id) {
        Equipment selectedEquipment = equipmentCombo.getValue();
        int equipmentId = selectedEquipment != null ? selectedEquipment.getId() : 0;
        Technician selectedTech = technicianCombo.getValue();
        Integer techId = selectedTech != null ? selectedTech.getId() : null;

        MaintenanceRequest req = new MaintenanceRequest(
                id,
                equipmentId,
                selectedEquipment != null ? selectedEquipment.getName() : "",
                problemArea.getText(),
                priorityCombo.getValue(),
                requestDatePicker.getValue(),
                techId,
                selectedTech != null ? selectedTech.getFullName() : "Unassigned",
                statusCombo.getValue()
        );
        req.setFaultTitle(faultTitleField.getText());
        req.setLocation(locationField.getText());
        req.setDueDate(dueDatePicker.getValue());
        req.setResolutionSummary(resolutionSummaryField.getText());
        return req;
    }

    private void saveOptionalRepairRecord(MaintenanceRequest request) throws SQLException {
        String actionTaken = actionTakenField.getText();
        if (actionTaken == null || actionTaken.isBlank()) {
            return;
        }
        double cost = parseCost(repairCostField.getText());
        MaintenanceRecord record = new MaintenanceRecord(
                request.getId(),
                request.getTechnicianId(),
                actionTaken,
                LocalDate.now(),
                cost
        );
        maintenanceService.addRepairRecord(record);
    }

    private double parseCost(String costText) {
        if (costText == null || costText.isBlank()) {
            return 0.0;
        }
        try {
            double cost = Double.parseDouble(costText.trim());
            if (!Double.isFinite(cost) || cost < 0) {
                throw new IllegalArgumentException("Repair cost must be a non-negative finite number.");
            }
            return cost;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric repair cost (e.g., 25.50).");
        }
    }

    private void setDefaults() {
        priorityCombo.setValue("Medium");
        requestDatePicker.setValue(LocalDate.now());
        statusCombo.setValue("Pending");
    }

    private static String safeLower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
