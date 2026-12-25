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
}
