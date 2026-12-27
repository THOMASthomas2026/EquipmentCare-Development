package com.equipmentcare.util;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import javafx.util.Duration;

import java.net.URL;
import java.util.prefs.Preferences;

/**
 * Shared Black Titanium UI utilities for inline banners, transitions, status pills, styled dialogs, and CSV escaping.
 */
public final class UiHelper {

    private static final String LIGHT_THEME_CLASS = "theme-light";
    private static final String THEME_KEY = "theme-v2";
    private static final Preferences THEME_STORE = Preferences.userNodeForPackage(UiHelper.class);

    private UiHelper() {
    }

    public static void playSubtleEntrance(Node node) {
        if (node == null) {
            return;
        }
        try {
            if (new com.equipmentcare.service.SettingsService().isReducedMotionEnabled()) {
                node.setOpacity(1.0);
                node.setTranslateY(0.0);
                return;
            }
        } catch (Exception ignored) {
        }
        node.setOpacity(0.0);
        node.setTranslateY(6.0);

        FadeTransition fade = new FadeTransition(Duration.millis(170), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);

        TranslateTransition slide = new TranslateTransition(Duration.millis(170), node);
        slide.setFromY(6.0);
        slide.setToY(0.0);

        new ParallelTransition(fade, slide).play();
    }

    public static void applyDarkTheme(Alert alert) {
        if (alert == null) {
            return;
        }
        DialogPane pane = alert.getDialogPane();
        URL cssUrl = UiHelper.class.getResource("/com/equipmentcare/styles/styles.css");
        if (cssUrl != null && !pane.getStylesheets().contains(cssUrl.toExternalForm())) {
            pane.getStylesheets().add(cssUrl.toExternalForm());
        }
        if (!pane.getStyleClass().contains("titanium-dialog")) {
            pane.getStyleClass().add("titanium-dialog");
        }
        alert.setOnShown(event -> UiHelper.applyTheme(pane.getScene()));
        UiHelper.applyTheme(pane.getScene());
    }

    public static void showSuccessBanner(Label banner, String message) {
        if (banner == null) {
            return;
        }
        banner.getStyleClass().removeAll("banner-error", "banner-info");
        if (!banner.getStyleClass().contains("banner-success")) {
            banner.getStyleClass().add("banner-success");
        }
        IconSystem.applyToLabel(banner, IconSystem.Icon.CHECK_CIRCLE, 15, IconSystem.COLOR_SUCCESS);
        banner.setText(message);
        banner.setVisible(true);
        banner.setManaged(true);
    }

    public static void showErrorBanner(Label banner, String message) {
        if (banner == null) {
            return;
        }
        banner.getStyleClass().removeAll("banner-success", "banner-info");
        if (!banner.getStyleClass().contains("banner-error")) {
            banner.getStyleClass().add("banner-error");
        }
        IconSystem.applyToLabel(banner, IconSystem.Icon.ALERT_TRIANGLE, 15, IconSystem.COLOR_DANGER);
        banner.setText(message);
        banner.setVisible(true);
        banner.setManaged(true);
    }

    public static void clearBanner(Label banner) {
        if (banner == null) {
            return;
        }
        banner.setGraphic(null);
        banner.setText("");
        banner.setVisible(false);
        banner.setManaged(false);
    }

    public static <T> Callback<TableColumn<T, String>, TableCell<T, String>> badgeCellFactory() {
        return col -> new TableCell<>() {
            private final Label pill = new Label();

            {
                pill.getStyleClass().add("status-pill");
                pill.setGraphicTextGap(5);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                pill.setText(item);
                pill.getStyleClass().removeIf(c -> c.startsWith("pill-"));
                pill.getStyleClass().add(resolvePillStyleClass(item));
                IconSystem.Icon statusIcon = IconSystem.statusIconFor(item);
                if (statusIcon != null) {
                    pill.setGraphic(IconSystem.create(statusIcon, 12, IconSystem.statusColorFor(item)));
                } else {
                    pill.setGraphic(null);
                }
                setGraphic(pill);
                setText(null);
            }
        };
    }

    public static String resolvePillStyleClass(String value) {
        if (value == null) {
            return "pill-neutral";
        }
        return switch (value.trim().toUpperCase()) {
            case "OPERATIONAL", "RESOLVED", "ACTIVE", "AVAILABLE", "COMPLETED", "EXCELLENT", "ON TRACK" -> "pill-green";
            case "ASSIGNED", "GOOD", "SCHEDULED", "MEDIUM" -> "pill-blue";
            case "IN PROGRESS", "BUSY", "DUE SOON" -> "pill-cyan";
            case "PENDING", "UNDER MAINTENANCE", "FAIR", "HIGH", "ON LEAVE" -> "pill-amber";
            case "OUT OF SERVICE", "CRITICAL", "POOR", "DISABLED", "REJECTED", "OVERDUE" -> "pill-red";
            case "RETIRED", "CANCELLED" -> "pill-neutral";
            default -> "pill-neutral";
        };
    }

    public static void showDetailDialog(String title, String headerText, String detailsBody) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(headerText);
        applyDarkTheme(alert);

        TextArea area = new TextArea(detailsBody);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(14);
        area.setPrefColumnCount(56);

        VBox box = new VBox(area);
        VBox.setVgrow(area, Priority.ALWAYS);
        alert.getDialogPane().setContent(box);
        alert.setResizable(true);
        alert.showAndWait();
    }

    public static String csvEscape(String value) {
        if (value == null) {
            return "\"\"";
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    /** Applies the persisted application theme to a scene. */
    public static void applyTheme(javafx.scene.Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }
        scene.getRoot().getStyleClass().remove(LIGHT_THEME_CLASS);
        if (isLightTheme()) {
            scene.getRoot().getStyleClass().add(LIGHT_THEME_CLASS);
        }
    }

    /** Toggles and persists the application theme. */
    public static void toggleTheme(javafx.scene.Scene scene) {
        THEME_STORE.put(THEME_KEY, isLightTheme() ? "dark" : "light");
        applyTheme(scene);
    }

    /** Configures a theme toggle button using the shared icon system. */
    public static void configureThemeToggle(javafx.scene.control.Button button, javafx.scene.Scene scene) {
        if (button == null) {
            return;
        }
        boolean light = isLightTheme();
        button.setGraphic(IconSystem.create(light ? IconSystem.Icon.SUN : IconSystem.Icon.MOON,
                14, light ? "#B09A70" : "#F1EEE6"));
        button.setText(light ? "Light" : "Dark");
        button.setTooltip(new javafx.scene.control.Tooltip(light
                ? "Switch to dark mode" : "Switch to light mode"));
    }

    private static boolean isLightTheme() {
        // The reference authentication card is the light emerald variant.
        // Users can still switch to the dark theme with the card toggle.
        return "light".equalsIgnoreCase(THEME_STORE.get(THEME_KEY, "light"));
    }
}
