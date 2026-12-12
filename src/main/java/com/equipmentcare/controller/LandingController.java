package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.ThemeManager;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.geometry.Rectangle2D;
import javafx.util.Duration;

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
    @FXML private StackPane founderPhoto;
    @FXML private StackPane equipmentIcon;
    @FXML private StackPane maintenanceIcon;
    @FXML private StackPane preventiveIcon;
    @FXML private StackPane workspaceIcon;
    @FXML private StackPane reportsIcon;
    @FXML private StackPane searchIcon;
    @FXML private Button homeNavButton;
    @FXML private Button aboutNavButton;
    @FXML private Button featuresNavButton;
    @FXML private Button processNavButton;
    @FXML private Button faqNavButton;
    @FXML private Button themeToggleBtn;
    @FXML private Button heroGetStartedBtn;
    @FXML private Button heroExploreBtn;
    @FXML private Button finalGetStartedBtn;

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
        loadFounderPhoto();
        ThemeManager.configureToggle(themeToggleBtn, landingScroll.getScene());
        applyIcon(heroGetStartedBtn, IconSystem.Icon.LOG_IN);
        applyIcon(finalGetStartedBtn, IconSystem.Icon.LOG_IN);
        applyIcon(equipmentIcon, IconSystem.Icon.PACKAGE_BOX);
        applyIcon(maintenanceIcon, IconSystem.Icon.WRENCH);
        applyIcon(preventiveIcon, IconSystem.Icon.CALENDAR_CLOCK);
        applyIcon(workspaceIcon, IconSystem.Icon.USERS);
        applyIcon(reportsIcon, IconSystem.Icon.BAR_CHART_3);
        applyIcon(searchIcon, IconSystem.Icon.SEARCH);
        setActiveNav(homeNavButton);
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
        setActiveNav(homeNavButton);
        scrollTo(homeSection);
    }

    @FXML
    private void handleAbout() {
        setActiveNav(aboutNavButton);
        scrollTo(aboutSection);
    }

    @FXML
    private void handleFeatures() {
        setActiveNav(featuresNavButton);
        scrollTo(featuresSection);
    }

    @FXML
    private void handleProcess() {
        setActiveNav(processNavButton);
        scrollTo(processSection);
    }

    @FXML
    private void handleFaq() {
        setActiveNav(faqNavButton);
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
        double targetValue = maxScroll == 0 ? 0 : Math.min(1, targetY / maxScroll);
        new Timeline(new KeyFrame(Duration.millis(320),
                new javafx.animation.KeyValue(landingScroll.vvalueProperty(), targetValue, Interpolator.EASE_BOTH))).play();
    }

    private void applyIcon(Button button, IconSystem.Icon icon) {
        if (button != null) {
            button.setGraphic(IconSystem.create(icon, 15, IconSystem.COLOR_ON_PRIMARY));
            button.setGraphicTextGap(8);
        }
    }

    private void applyIcon(StackPane target, IconSystem.Icon icon) {
        if (target != null) {
            target.getChildren().setAll(IconSystem.create(icon, 19, "#B09A70"));
        }
    }

    private void loadFounderPhoto() {
        if (founderPhoto == null) {
            return;
        }
        var resource = getClass().getResource("/com/equipmentcare/assets/team/thomas-tadege-eshibel.png");
        if (resource == null) {
            return;
        }
        Image image = new Image(resource.toExternalForm(), false);
        double cropSize = Math.min(image.getWidth(), image.getHeight());
        double cropX = (image.getWidth() - cropSize) / 2.0;
        double cropY = (image.getHeight() - cropSize) / 2.0;

        ImageView portrait = new ImageView(image);
        portrait.setViewport(new Rectangle2D(cropX, cropY, cropSize, cropSize));
        portrait.setFitWidth(178);
        portrait.setFitHeight(178);
        portrait.setPreserveRatio(false);
        portrait.setClip(new Circle(89, 89, 89));
        portrait.setAccessibleText("Portrait of Thomas Tadege Eshibel");
        founderPhoto.getChildren().setAll(portrait);
    }

    private void setActiveNav(Button active) {
        Button[] navigation = {homeNavButton, aboutNavButton, featuresNavButton, processNavButton, faqNavButton};
        for (Button button : navigation) {
            if (button != null) {
                button.getStyleClass().remove("landing-nav-link-active");
            }
        }
        if (active != null && !active.getStyleClass().contains("landing-nav-link-active")) {
            active.getStyleClass().add("landing-nav-link-active");
        }
    }
}
