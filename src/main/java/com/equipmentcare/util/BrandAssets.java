package com.equipmentcare.util;

import com.equipmentcare.service.ProfilePhotoService;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local vector brand assets for EquipmentCare — Orbit Core Identity:
 * minimal aerospace Orbit Core emblem, full wordmark lockup, interactive 3D showcase helpers,
 * OAuth provider marks, empty states, and circular user avatars.
 */
public final class BrandAssets {

    private BrandAssets() {
    }

    /**
     * Orbit Core emblem:
     * Precision chamfered central engineering core surrounded by a tilted orbital ring
     * and an orbiting telemetry marker node. Clean white, silver, soft blue & deep blue geometry.
     */
    public static Node createIconLogo(double size) {
        Group emblem = new Group();

        // Subtle deep-space frame circle
        Circle backdrop = new Circle(32.0, 32.0, 29.0);
        backdrop.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0B1020")),
                new Stop(1, Color.web("#10182A"))));
        backdrop.setStroke(Color.web("#1C2942"));
        backdrop.setStrokeWidth(1.5);

        // Tilted orbital ring arc (open sweep behind & across core)
        Group orbitGroup = new Group();
        Arc orbitBack = new Arc(32.0, 32.0, 22.5, 9.2, 24, 308);
        orbitBack.setType(ArcType.OPEN);
        orbitBack.setFill(Color.TRANSPARENT);
        orbitBack.setStroke(Color.web("#357CF6"));
        orbitBack.setStrokeWidth(2.4);
        orbitBack.setStrokeLineCap(StrokeLineCap.ROUND);

        Arc orbitAccent = new Arc(32.0, 32.0, 22.5, 9.2, 195, 130);
        orbitAccent.setType(ArcType.OPEN);
        orbitAccent.setFill(Color.TRANSPARENT);
        orbitAccent.setStroke(Color.web("#79AAFF"));
        orbitAccent.setStrokeWidth(2.6);
        orbitAccent.setStrokeLineCap(StrokeLineCap.ROUND);

        // Orbital telemetry satellite marker riding upper-right trajectory
        Circle markerHalo = new Circle(51.5, 27.6, 5.2, Color.web("#0B1020"));
        Circle markerDot = new Circle(51.5, 27.6, 3.3, Color.web("#F2F5FC"));
        markerDot.setStroke(Color.web("#79AAFF"));
        markerDot.setStrokeWidth(1.4);

        orbitGroup.getChildren().addAll(orbitBack, orbitAccent, markerHalo, markerDot);
        orbitGroup.getTransforms().add(new Rotate(-28, 32.0, 32.0));

        // Central chamfered geometric engineering core (octagonal prism silhouette)
        Polygon outerCore = new Polygon(
                27.0, 20.5,
                37.0, 20.5,
                43.5, 27.0,
                43.5, 37.0,
                37.0, 43.5,
                27.0, 43.5,
                20.5, 37.0,
                20.5, 27.0
        );
        outerCore.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#F2F5FC")),
                new Stop(1, Color.web("#A5B5CE"))));
        outerCore.setStroke(Color.web("#151E32"));
        outerCore.setStrokeWidth(1.2);

        // Inner deep-blue core aperture + vertical alignment crosshair bar
        Circle innerAperture = new Circle(32.0, 32.0, 5.4, Color.web("#080D18"));
        innerAperture.setStroke(Color.web("#357CF6"));
        innerAperture.setStrokeWidth(1.6);

        Circle coreBeacon = new Circle(32.0, 32.0, 2.0, Color.web("#79AAFF"));

        emblem.getChildren().addAll(backdrop, outerCore, innerAperture, coreBeacon, orbitGroup);

        double scale = size / 64.0;
        emblem.getTransforms().add(new Scale(scale, scale, 0, 0));
        return new Group(emblem);
    }

    /**
     * Renders the Orbit Core emblem into a transparent raster Image for Stage window icons.
     */
    public static Image createWindowIconImage(double size) {
        Node logo = createIconLogo(size);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        WritableImage image = new WritableImage((int) Math.ceil(size), (int) Math.ceil(size));
        return logo.snapshot(params, image);
    }

    /**
     * Full EquipmentCare — Orbit Core horizontal brand lockup.
     */
    public static HBox createFullLogo(double iconSize, boolean darkBackground) {
        return createFullLogo(iconSize, darkBackground, "ORBIT CORE  •  ENGINEERING TELEMETRY");
    }

    public static HBox createFullLogo(double iconSize, boolean darkBackground, String subtitleText) {
        Node icon = createIconLogo(iconSize);

        Label title = new Label("EquipmentCare");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(16, iconSize * 0.44)));
        title.setTextFill(darkBackground ? Color.web("#F2F5FC") : Color.web("#0F172A"));

        Label tag = new Label(subtitleText);
        tag.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(9.0, iconSize * 0.19)));
        tag.setTextFill(Color.web("#79AAFF"));

        VBox textCol = new VBox(1.5, title, tag);
        textCol.setAlignment(Pos.CENTER_LEFT);

        HBox row = new HBox(12, icon, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    public static StackPane createEngineeringHeroCard(double width, double height) {
        Node satellite3d = OrbitalSpacecraft3D.createSpacecraftViewport(width, height, true, 1.0, true);
        StackPane card = new StackPane(satellite3d);
        card.setPrefSize(width, height);
        card.setMinSize(220, 180);
        return card;
    }

    public static Node createEngineeringIllustration() {
        return createEngineeringHeroCard(360, 220);
    }

    public static Node createGoogleIcon(double size) {
        Group g = new Group();
        SVGPath blue = new SVGPath();
        blue.setContent("M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17z");
        blue.setFill(Color.web("#4285F4"));
        SVGPath green = new SVGPath();
        green.setContent("M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24z");
        green.setFill(Color.web("#34A853"));
        SVGPath yellow = new SVGPath();
        yellow.setContent("M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14z");
        yellow.setFill(Color.web("#FBBC05"));
        SVGPath red = new SVGPath();
        red.setContent("M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96z");
        red.setFill(Color.web("#EA4335"));
        g.getChildren().addAll(blue, green, yellow, red);
        double scale = size / 24.0;
        g.getTransforms().add(new Scale(scale, scale, 0, 0));
        return new Group(g);
    }

    public static Node createGithubIcon(double size) {
        SVGPath mark = new SVGPath();
        mark.setContent("M12 .5C5.65.5.5 5.65.5 12c0 5.08 3.29 9.39 7.86 10.91.57.11.78-.25.78-.55 0-.27-.01-1.17-.02-2.12-3.2.69-3.88-1.36-3.88-1.36-.52-1.33-1.28-1.68-1.28-1.68-1.05-.72.08-.71.08-.71 1.16.08 1.77 1.19 1.77 1.19 1.03 1.76 2.7 1.25 3.36.96.1-.75.4-1.25.73-1.54-2.55-.29-5.23-1.28-5.23-5.68 0-1.26.45-2.28 1.19-3.09-.12-.29-.52-1.46.11-3.05 0 0 .97-.31 3.18 1.18a11.06 11.06 0 0 1 5.8 0c2.21-1.49 3.18-1.18 3.18-1.18.63 1.59.23 2.76.11 3.05.74.81 1.19 1.83 1.19 3.09 0 4.41-2.69 5.39-5.25 5.67.41.36.78 1.06.78 2.14 0 1.55-.01 2.8-.01 3.18 0 .31.21.67.79.55A11.51 11.51 0 0 0 23.5 12C23.5 5.65 18.35.5 12 .5z");
        mark.setFill(Color.web("#F2F5FC"));
        double scale = size / 24.0;
        mark.getTransforms().add(new Scale(scale, scale, 0, 0));
        return new Group(mark);
    }

    public static VBox createEmptyState(String title, String subtitle) {
        return createEmptyState(IconSystem.Icon.PACKAGE_BOX, title, subtitle);
    }

    public static VBox createEmptyState(IconSystem.Icon iconType, String title, String subtitle) {
        Node icon = IconSystem.create(
                iconType != null ? iconType : IconSystem.Icon.PACKAGE_BOX,
                34,
                IconSystem.COLOR_MUTED
        );
        icon.setOpacity(0.85);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("empty-state-title");

        Label subLbl = new Label(subtitle);
        subLbl.getStyleClass().add("empty-state-subtitle");
        subLbl.setWrapText(true);

        VBox box = new VBox(8, icon, titleLbl, subLbl);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("empty-state-box");
        return box;
    }

    public static Node createAvatarNode(String fullName, String photoPath, double diameter) {
        double radius = diameter / 2.0;

        Path resolved = ProfilePhotoService.resolveStoredPhotoPath(photoPath);
        if (resolved != null && Files.isRegularFile(resolved)) {
            try {
                Image img = new Image(
                        resolved.toUri().toString(),
                        diameter * 2.0,
                        diameter * 2.0,
                        true,
                        true,
                        false
                );
                if (!img.isError() && img.getWidth() > 0) {
                    ImageView iv = new ImageView(img);
                    iv.setFitWidth(diameter);
                    iv.setFitHeight(diameter);
                    iv.setPreserveRatio(false);
                    iv.setSmooth(true);
                    iv.setClip(new Circle(radius, radius, radius));

                    Circle ring = new Circle(radius, Color.TRANSPARENT);
                    ring.setStroke(Color.web("#357CF6"));
                    ring.setStrokeWidth(Math.max(1.2, diameter * 0.04));

                    StackPane wrap = new StackPane(iv, ring);
                    wrap.setMinSize(diameter, diameter);
                    wrap.setPrefSize(diameter, diameter);
                    wrap.setMaxSize(diameter, diameter);
                    return wrap;
                }
            } catch (Exception ignored) {
            }
        }

        Circle bg = new Circle(radius);
        bg.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#151E32")),
                new Stop(1, Color.web("#1E3560"))));
        bg.setStroke(Color.web("#357CF6"));
        bg.setStrokeWidth(Math.max(1.2, diameter * 0.04));

        Label initials = new Label(extractInitials(fullName));
        initials.setTextFill(Color.web("#F2F5FC"));
        initials.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(10.0, diameter * 0.36)));

        StackPane fallback = new StackPane(bg, initials);
        fallback.setMinSize(diameter, diameter);
        fallback.setPrefSize(diameter, diameter);
        fallback.setMaxSize(diameter, diameter);
        return fallback;
    }

    public static String extractInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "EC";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    // SVGPath import bridge retained cleanly via java class reference inside method bodies
    private static final class SVGPath extends javafx.scene.shape.SVGPath {

    }
}


