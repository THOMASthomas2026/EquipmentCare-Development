package com.equipmentcare.util;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Centralized Lucide-compatible outline vector icon system (24x24 viewBox).
 * Ensures consistent stroke weight, sizing, coloring, and semantic iconography across EquipmentCare.
 */
public final class IconSystem {

    public static final String COLOR_DEFAULT = UiPalette.BRAND_GREEN;
    public static final String COLOR_MUTED = UiPalette.TEXT_MUTED;
    public static final String COLOR_PRIMARY = UiPalette.SURFACE;
    public static final String COLOR_ON_PRIMARY = UiPalette.TEXT_PRIMARY;
    public static final String COLOR_ON_SUCCESS = UiPalette.SURFACE;
    public static final String COLOR_ACCENT = UiPalette.HOVER_GREEN;
    public static final String COLOR_SOFT_BLUE = UiPalette.MINT_SURFACE;
    public static final String COLOR_CYAN = UiPalette.ACTION_GREEN;
    public static final String COLOR_SUCCESS = UiPalette.ACTION_GREEN;
    public static final String COLOR_WARNING = UiPalette.WARNING;
    public static final String COLOR_DANGER = UiPalette.DANGER;

    public enum Icon {
        LAYOUT_DASHBOARD(
                "M3 3h7v9H3z M14 3h7v5h-7z M14 12h7v9h-7z M3 16h7v5H3z"
        ),
        MONITOR(
                "M2 4h20v13H2z M8 21h8 M12 17v4"
        ),
        WRENCH(
                "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"
        ),
        CALENDAR_CLOCK(
                "M21 7.5V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h3.5 M16 2v4 M8 2v4 M3 10h5 M17.5 17.5 16 16.3V14 M22 16a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z"
        ),
        USERS(
                "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75"
        ),
        USER_COG(
                "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M19 15a3 3 0 1 0 0 6 3 3 0 0 0 0-6z M19 13.5v1.5 M19 21v1.5 M16.4 16.5l1.3.75 M20.3 18.75l1.3.75 M16.4 19.5l1.3-.75 M20.3 17.25l1.3-.75"
        ),
        BAR_CHART_3(
                "M3 3v18h18 M18 17V9 M13 17V5 M8 17v-3"
        ),
        SETTINGS(
                "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"
        ),
        SUN(
                "M12 2v2 M12 20v2 M4.93 4.93l1.41 1.41 M17.66 17.66l1.41 1.41 M2 12h2 M20 12h2 M4.93 19.07l1.41-1.41 M17.66 6.34l1.41-1.41 M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0z"
        ),
        MOON(
                "M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"
        ),
        USER(
                "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2 M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z"
        ),
        LOG_OUT(
                "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9"
        ),
        BELL(
                "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9 M10.3 21a1.94 1.94 0 0 0 3.4 0"
        ),
        PLUS(
                "M5 12h14 M12 5v14"
        ),
        SAVE(
                "M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z M17 21v-8H7v8 M7 3v5h8"
        ),
        PENCIL(
                "M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z M15 5l4 4"
        ),
        TRASH_2(
                "M3 6h18 M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6 M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2 M10 11v6 M14 11v6"
        ),
        SEARCH(
                "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M21 21l-4.3-4.3"
        ),
        FILTER(
                "M22 3H2l8 9.46V19l4 2v-8.54L22 3z"
        ),
        REFRESH_CW(
                "M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8 M3 3v5h5 M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16 M16 16h5v5"
        ),
        DOWNLOAD(
                "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3"
        ),
        UPLOAD(
                "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M17 8l-5-5-5 5 M12 3v12"
        ),
        EYE(
                "M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"
        ),
        EYE_OFF(
                "M3 3l18 18 M10.58 10.58a2 2 0 0 0 2.83 2.83 M9.88 4.24A10.94 10.94 0 0 1 12 4c7 0 10 8 10 8a18.5 18.5 0 0 1-3.16 4.19 M6.61 6.61C3.91 8.46 2 12 2 12s3 8 10 8a10.9 10.9 0 0 0 3.39-.54"
        ),
        X(
                "M18 6 6 18 M6 6l12 12"
        ),
        X_CIRCLE(
                "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M15 9l-6 6 M9 9l6 6"
        ),
        CHECK(
                "M20 6 9 17l-5-5"
        ),
        CHECK_CIRCLE(
                "M22 11.08V12a10 10 0 1 1-5.93-9.14 M22 4 12 14.01l-3-3"
        ),
        ARROW_LEFT(
                "M19 12H5 M12 19l-7-7 7-7"
        ),
        USER_PLUS(
                "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M19 8v6 M22 11h-6"
        ),
        USER_CHECK(
                "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M16 11l2 2 4-4"
        ),
        PLAY(
                "M6 3l14 9-14 9V3z"
        ),
        CLOCK(
                "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 6v6l4 2"
        ),
        ACTIVITY(
                "M22 12h-4l-3 9L9 3l-3 9H2"
        ),
        ALERT_TRIANGLE(
                "M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z M12 9v4 M12 17h.01"
        ),
        ALERT_CIRCLE(
                "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 8v4 M12 16h.01"
        ),
        FLAG(
                "M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z M4 22v-7"
        ),
        MAP_PIN(
                "M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z M12 13a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"
        ),
        FOLDER(
                "M4 20h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.93a2 2 0 0 1-1.66-.9l-.82-1.2A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13c0 1.1.9 2 2 2Z"
        ),
        TAG(
                "M12 2H2v10l9.29 9.29c.94.94 2.48.94 3.42 0l6.58-6.58c.94-.94.94-2.48 0-3.42L12 2Z M7 7h.01"
        ),
        HASH(
                "M4 9h16 M4 15h16 M10 3 8 21 M16 3l-2 18"
        ),
        FILE_TEXT(
                "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8 M10 9H8"
        ),
        LOCK(
                "M5 11h14v10H5z M7 11V7a5 5 0 0 1 10 0v4"
        ),
        MAIL(
                "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M22 7l-10 6L2 7"
        ),
        SHIELD(
                "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"
        ),
        PACKAGE_BOX(
                "M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z M3.3 7l8.7 5 8.7-5 M12 22V12"
        ),
        HISTORY(
                "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8 M3 3v5h5 M12 7v5l4 2"
        ),
        DOLLAR_SIGN(
                "M12 2v20 M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"
        ),
        KEY(
                "M2 18v3c0 .6.4 1 1 1h4v-3h3v-3h2l1.4-1.4a6.5 6.5 0 1 0-4-4Z M16.5 7.5h.01"
        ),
        IMAGE(
                "M3 5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5z M8.5 10a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3z M21 15l-5-5L5 21"
        ),
        LOG_IN(
                "M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4 M10 17l5-5-5-5 M15 12H3"
        ),
        CLIPBOARD_LIST(
                "M8 2h8v4H8z M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2 M12 11h4 M12 16h4 M8 11h.01 M8 16h.01"
        ),
        LAYERS(
                "M12 2 2 7l10 5 10-5-10-5z M2 17l10 5 10-5 M2 12l10 5 10-5"
        );

        private final String pathData;

        Icon(String pathData) {
            this.pathData = pathData;
        }

        public String pathData() {
            return pathData;
        }
    }

    private IconSystem() {
    }

    /** Creates an outline vector icon sized cleanly on a 24x24 viewBox using default neutral stroke. */
    public static Node create(Icon icon, double size) {
        return create(icon, size, COLOR_DEFAULT);
    }

    /** Creates an outline vector icon sized cleanly on a 24x24 viewBox with explicit stroke color. */
    public static Node create(Icon icon, double size, String colorHex) {
        SVGPath path = new SVGPath();
        path.setContent(icon.pathData());
        path.setFill(Color.TRANSPARENT);
        path.setStroke(Color.web(colorHex != null ? colorHex : COLOR_DEFAULT));
        path.setStrokeWidth(1.85);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);

        // Anchor 24x24 bounds so scaling preserves exact icon alignment regardless of path bounding box
        SVGPath boundsAnchor = new SVGPath();
        boundsAnchor.setContent("M0 0 M24 24");
        boundsAnchor.setFill(Color.TRANSPARENT);
        boundsAnchor.setStroke(Color.TRANSPARENT);

        Group group = new Group(boundsAnchor, path);
        double scale = size / 24.0;
        group.setScaleX(scale);
        group.setScaleY(scale);

        StackPane box = new StackPane(new Group(group));
        box.setAlignment(Pos.CENTER);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        box.getStyleClass().add("app-icon");
        return box;
    }

    /** Applies an outline icon to a button or toggle button while keeping existing text aligned. */
    public static void applyToButton(ButtonBase btn, Icon icon, double size) {
        applyToButton(btn, icon, size, COLOR_DEFAULT);
    }

    /** Applies an outline icon with explicit color to a button or toggle button. */
    public static void applyToButton(ButtonBase btn, Icon icon, double size, String colorHex) {
        if (btn == null || icon == null) {
            return;
        }
        btn.setGraphic(create(icon, size, colorHex));
        btn.setGraphicTextGap(8);
    }

    /** Applies an outline icon to a label (KPI headers, section titles, status pills, banners). */
    public static void applyToLabel(Labeled label, Icon icon, double size, String colorHex) {
        if (label == null || icon == null) {
            return;
        }
        label.setGraphic(create(icon, size, colorHex));
        label.setGraphicTextGap(7);
    }

    /** Creates a compact icon-only action button for table rows or inline controls with tooltip and a11y text. */
    public static Button createIconActionButton(Icon icon, String tooltipText, String styleClass, Runnable onAction) {
        String strokeColor = "table-action-btn-danger".equals(styleClass) ? COLOR_DANGER
                : "table-action-btn-success".equals(styleClass) ? COLOR_SUCCESS
                : "table-action-btn-accent".equals(styleClass) ? COLOR_ACCENT
                : COLOR_DEFAULT;
        Button btn = new Button();
        btn.setGraphic(create(icon, 14, strokeColor));
        btn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        btn.getStyleClass().add("table-action-btn");
        if (styleClass != null && !styleClass.isBlank()) {
            btn.getStyleClass().add(styleClass);
        }
        if (tooltipText != null && !tooltipText.isBlank()) {
            btn.setTooltip(new Tooltip(tooltipText));
            btn.setAccessibleText(tooltipText);
        }
        btn.setFocusTraversable(false);
        btn.setOnAction(e -> {
            if (onAction != null) {
                onAction.run();
            }
        });
        return btn;
    }

    /** Maps workflow, condition, and priority labels to consistent semantic icons. */
    public static Icon statusIconFor(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase();
        return switch (normalized) {
            case "pending" -> Icon.CLOCK;
            case "assigned" -> Icon.USER_CHECK;
            case "in progress" -> Icon.WRENCH;
            case "resolved", "operational", "completed", "active" -> Icon.CHECK_CIRCLE;
            case "rejected", "disabled", "out of service" -> Icon.X_CIRCLE;
            case "overdue", "under maintenance" -> Icon.ALERT_TRIANGLE;
            case "critical" -> Icon.ALERT_CIRCLE;
            case "high" -> Icon.FLAG;
            case "medium" -> Icon.ACTIVITY;
            case "low" -> Icon.CHECK;
            default -> null;
        };
    }
    /** Maps workflow, condition, and priority labels to consistent Orbital semantic stroke colors. */
    public static String statusColorFor(String value) {
        if (value == null) {
            return COLOR_DEFAULT;
        }
        String normalized = value.trim().toLowerCase();
        return switch (normalized) {
            case "pending", "medium", "under maintenance" -> COLOR_WARNING;
            case "assigned" -> COLOR_ACCENT;
            case "in progress" -> COLOR_CYAN;
            case "resolved", "operational", "completed", "active", "low" -> COLOR_SUCCESS;
            case "rejected", "disabled", "out of service", "overdue", "critical", "high" -> COLOR_DANGER;
            default -> COLOR_DEFAULT;
        };
    }
}
