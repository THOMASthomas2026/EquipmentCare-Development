package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.ThemeManager;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;

/**
 * Public entry point for EquipmentCare.  The controller deliberately owns only
 * presentation navigation so the landing page stays independent from the
 * authenticated workspaces and their data services.
 */
public class LandingController {

    @FXML private ScrollPane landingScroll;
    @FXML private VBox landingContent;
    @FXML private VBox homeSection;
    @FXML private VBox aboutSection;
    @FXML private VBox featuresSection;
    @FXML private VBox processSection;
    @FXML private VBox faqSection;
    @FXML private StackPane brandLogo;
    @FXML private StackPane footerLogo;
    @FXML private Button themeToggleBtn;
    @FXML private Button heroGetStartedBtn;
    @FXML private Button heroExploreBtn;
    @FXML private Button finalGetStartedBtn;
    @FXML private Button footerGetStartedBtn;

    @FXML
    private void initialize() {
        if (brandLogo != null) {
            brandLogo.getChildren().setAll(
                    BrandAssets.createFullLogo(38, true, "EQUIPMENT MANAGEMENT & MAINTENANCE SYSTEM"));
        }
        if (footerLogo != null) {
            footerLogo.getChildren().setAll(
                    BrandAssets.createFullLogo(30, true, "EQUIPMENTCARE / ACADEMIC PROJECT"));
        }
        ThemeManager.configureToggle(themeToggleBtn, landingScroll.getScene());
        applyIcon(heroGetStartedBtn, IconSystem.Icon.LOG_IN);
        applyIcon(finalGetStartedBtn, IconSystem.Icon.LOG_IN);
        applyIcon(footerGetStartedBtn, IconSystem.Icon.LOG_IN);
    }

    @FXML
    private void handleToggleTheme() {
        ThemeManager.toggle(themeToggleBtn.getScene());
        ThemeManager.configureToggle(themeToggleBtn, themeToggleBtn.getScene());
    }

    @FXML
    private void handleGetStarted() {
        MainApp.showLogin();
    }

    @FXML
    private void handleHome() {
        scrollTo(homeSection);
    }

    @FXML
    private void handleAbout() {
        scrollTo(aboutSection);
    }

    @FXML
    private void handleFeatures() {
        scrollTo(featuresSection);
    }

    @FXML
    private void handleProcess() {
        scrollTo(processSection);
    }

    @FXML
    private void handleFaq() {
        scrollTo(faqSection);
    }

    private void scrollTo(Node target) {
        if (target == null || landingScroll == null || landingContent == null) {
            return;
        }
        landingContent.applyCss();
        landingContent.layout();
        double contentHeight = landingContent.getBoundsInLocal().getHeight();
        double viewportHeight = landingScroll.getViewportBounds().getHeight();
        double maxScroll = Math.max(0, contentHeight - viewportHeight);
        double targetY = target.getBoundsInParent().getMinY();
        landingScroll.setVvalue(maxScroll == 0 ? 0 : Math.min(1, targetY / maxScroll));
    }

    private void applyIcon(Button button, IconSystem.Icon icon) {
        if (button != null) {
            button.setGraphic(IconSystem.create(icon, 15, IconSystem.COLOR_ON_PRIMARY));
            button.setGraphicTextGap(8);
        }
    }
}
