package com.equipmentcare.util;

import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.SettingsService;
import javafx.animation.AnimationTimer;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Box;
import javafx.scene.shape.Circle;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Line;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Sphere;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.geometry.Pos;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Scale;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Local vector brand assets for EquipmentCare — Orbit Core Identity:
 * minimal aerospace Orbit Core emblem, full wordmark lockup, interactive 3D showcase helpers,
 * OAuth provider marks, empty states, and circular user avatars.
 */
public final class BrandAssets {

    private static final int DEFAULT_PORTRAIT_COUNT = 10;

    private BrandAssets() {
    }

    /**
     * Orbit Core emblem:
     * Precision chamfered central engineering core surrounded by a tilted orbital ring
     * and an orbiting telemetry marker node. Clean warm white, charcoal, and gold geometry.
     */
    public static Node createIconLogo(double size) {
        Group emblem = new Group();

        // Subtle deep-space frame circle
        Circle backdrop = new Circle(32.0, 32.0, 29.0);
        backdrop.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#101010")),
                new Stop(1, Color.web("#191919"))));
        backdrop.setStroke(Color.web("#303030"));
        backdrop.setStrokeWidth(1.5);

        // Tilted orbital ring arc (open sweep behind & across core)
        Group orbitGroup = new Group();
        Arc orbitBack = new Arc(32.0, 32.0, 22.5, 9.2, 24, 308);
        orbitBack.setType(ArcType.OPEN);
        orbitBack.setFill(Color.TRANSPARENT);
        orbitBack.setStroke(Color.web("#B09A70"));
        orbitBack.setStrokeWidth(2.4);
        orbitBack.setStrokeLineCap(StrokeLineCap.ROUND);

        Arc orbitAccent = new Arc(32.0, 32.0, 22.5, 9.2, 195, 130);
        orbitAccent.setType(ArcType.OPEN);
        orbitAccent.setFill(Color.TRANSPARENT);
        orbitAccent.setStroke(Color.web("#D9C9A7"));
        orbitAccent.setStrokeWidth(2.6);
        orbitAccent.setStrokeLineCap(StrokeLineCap.ROUND);

        // Orbital telemetry satellite marker riding upper-right trajectory
        Circle markerHalo = new Circle(51.5, 27.6, 5.2, Color.web("#101010"));
        Circle markerDot = new Circle(51.5, 27.6, 3.3, Color.web("#F5F3EC"));
        markerDot.setStroke(Color.web("#D9C9A7"));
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
                new Stop(0, Color.web("#F5F3EC")),
                new Stop(1, Color.web("#A6A6A6"))));
        outerCore.setStroke(Color.web("#232323"));
        outerCore.setStrokeWidth(1.2);

        // Inner deep-blue core aperture + vertical alignment crosshair bar
        Circle innerAperture = new Circle(32.0, 32.0, 5.4, Color.web("#101010"));
        innerAperture.setStroke(Color.web("#B09A70"));
        innerAperture.setStrokeWidth(1.6);

        Circle coreBeacon = new Circle(32.0, 32.0, 2.0, Color.web("#D9C9A7"));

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

        Label title = new Label("SIT EquipmentCare");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(16, iconSize * 0.44)));
        title.setTextFill(darkBackground ? Color.web("#F5F3EC") : Color.web("#191919"));

        Label tag = new Label(subtitleText);
        tag.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(9.0, iconSize * 0.19)));
        tag.setTextFill(Color.web("#B09A70"));

        VBox textCol = new VBox(1.5, title, tag);
        textCol.setAlignment(Pos.CENTER_LEFT);

        HBox row = new HBox(12, icon, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("brand-lockup");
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
        mark.setFill(Color.web("#F5F3EC"));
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
                    ring.setStroke(Color.web("#B09A70"));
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

        Node realPortrait = createDefaultPortrait(fullName, diameter);
        if (realPortrait != null) {
            return realPortrait;
        }

        Circle bg = new Circle(radius);
        bg.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#232323")),
                new Stop(1, Color.web("#4A3B16"))));
        bg.setStroke(Color.web("#B09A70"));
        bg.setStrokeWidth(Math.max(1.2, diameter * 0.04));

        Label initials = new Label(extractInitials(fullName));
        initials.setTextFill(Color.web("#F5F3EC"));
        initials.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(10.0, diameter * 0.36)));

        StackPane fallback = new StackPane(bg, initials);
        fallback.setMinSize(diameter, diameter);
        fallback.setPrefSize(diameter, diameter);
        fallback.setMaxSize(diameter, diameter);
        return fallback;
    }

    /**
     * Uses a bundled, real portrait for accounts without a user-uploaded photo.
     * The selection is deterministic, so the same account keeps the same avatar across screens.
     */
    private static Node createDefaultPortrait(String fullName, double diameter) {
        String safeName = fullName == null ? "" : fullName.trim().toLowerCase(Locale.ROOT);
        int portraitNumber = Math.floorMod(safeName.hashCode(), DEFAULT_PORTRAIT_COUNT) + 1;
        String resource = String.format(Locale.ROOT,
                "/com/equipmentcare/assets/portraits/portrait-%02d.jpg", portraitNumber);
        try {
            var url = BrandAssets.class.getResource(resource);
            if (url == null) {
                return null;
            }
            double radius = diameter / 2.0;
            Image image = new Image(url.toExternalForm(), diameter * 2.0, diameter * 2.0, true, true, false);
            if (image.isError() || image.getWidth() <= 0) {
                return null;
            }
            ImageView view = new ImageView(image);
            view.setFitWidth(diameter);
            view.setFitHeight(diameter);
            view.setPreserveRatio(false);
            view.setSmooth(true);
            view.setClip(new Circle(radius, radius, radius));

            Circle ring = new Circle(radius, Color.TRANSPARENT);
            ring.setStroke(Color.web("#B09A70"));
            ring.setStrokeWidth(Math.max(1.2, diameter * 0.04));
            StackPane avatar = new StackPane(view, ring);
            avatar.setMinSize(diameter, diameter);
            avatar.setPrefSize(diameter, diameter);
            avatar.setMaxSize(diameter, diameter);
            return avatar;
        } catch (RuntimeException ignored) {
            return null;
        }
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

    /**
     * Refined real-time 3D Earth-observation satellite modeled with realistic aerospace proportions:
     * - Chamfered octagonal bus with gold Kapton MLI insulation & radiator louver panels
     * - Multi-spectral optical telescope payload, sunshade hood, star tracker & magnetometer boom
     * - Gimbaled parabolic high-gain dish antenna with feed tripod struts
     * - Dual rotary drives (SADA), V-truss deployment yokes, and 6 articulated silicon photovoltaic panels
     * - Restrained distant curved Earth horizon & sparse twinkling deep-space starfield
     * - Slow (~58s/rev) continuous orbital drift, zero per-frame allocations, and damped mouse parallax.
     */
    public static final class OrbitalSpacecraft3D {

        private record StarNode(Sphere star, double phase, double freq) {
        }

        private OrbitalSpacecraft3D() {
        }

        public static Node createSpacecraftViewport(double width, double height, boolean interactive, double scaleFactor) {
            return createSpacecraftViewport(width, height, interactive, scaleFactor, false);
        }

        public static Node createSpacecraftViewport(double width, double height,
                                                    boolean interactive, double scaleFactor,
                                                    boolean showEarthAndStars) {
            boolean reducedMotion = false;
            try {
                reducedMotion = new SettingsService().isReducedMotionEnabled();
            } catch (Exception ignored) {
            }

            if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
                return createVectorFallbackSpacecraft(width, height, showEarthAndStars);
            }

            PhongMaterial goldFoil = createGoldMliMaterial();
            PhongMaterial titanium = createTitaniumMaterial();
            PhongMaterial aluminum = createAluminumMaterial();
            PhongMaterial darkCarbon = createCarbonMaterial();
            PhongMaterial radiatorSilver = createRadiatorMaterial();
            PhongMaterial solarCell = createSolarArrayMaterial();
            PhongMaterial dishComposite = createCompositeDishMaterial();
            PhongMaterial opticsLens = createOpticsMaterial();

            // =========================================================================
            // LAYER 1: SPARSE DISTANT STARFIELD (CALM, RESTRAINED)
            // =========================================================================
            Group starsLayer = new Group();
            List<StarNode> animatedStars = new ArrayList<>();
            if (showEarthAndStars) {
                Random rng = new Random(20261129L);
                PhongMaterial softStar = new PhongMaterial(Color.web("#A5B5CE"));
                softStar.setSpecularColor(Color.web("#F2F5FC"));
                PhongMaterial blueStar = new PhongMaterial(Color.web("#79AAFF"));
                blueStar.setSpecularColor(Color.web("#F2F5FC"));

                for (int i = 0; i < 28; i++) {
                    double sx = (rng.nextDouble() - 0.5) * 1450.0;
                    double sy = (rng.nextDouble() - 0.5) * 960.0;
                    double sz = 720.0 + rng.nextDouble() * 440.0;
                    double radius = 0.70 + rng.nextDouble() * 0.90;

                    Sphere star = new Sphere(radius, 8);
                    star.setMaterial(i % 5 == 0 ? blueStar : softStar);
                    star.setTranslateX(sx);
                    star.setTranslateY(sy);
                    star.setTranslateZ(sz);
                    starsLayer.getChildren().add(star);

                    if (i % 3 == 0) {
                        animatedStars.add(new StarNode(star, rng.nextDouble() * Math.PI * 2.0,
                                0.30 + rng.nextDouble() * 0.35));
                    }
                }
            }

            // =========================================================================
            // LAYER 2: RESTRAINED DISTANT CURVED EARTH HORIZON
            // =========================================================================
            Group earthLayer = new Group();
            Rotate earthSpin = new Rotate(14, Rotate.Y_AXIS);
            if (showEarthAndStars) {
                Sphere earthSphere = new Sphere(620, 96);
                earthSphere.setMaterial(createEarthSurfaceMaterial());
                earthSphere.setTranslateX(210);
                earthSphere.setTranslateY(810);
                earthSphere.setTranslateZ(660);
                earthSphere.getTransforms().add(earthSpin);

                Sphere atmosphereRim = new Sphere(631, 72);
                PhongMaterial atmoMat = new PhongMaterial(Color.rgb(53, 124, 246, 0.08));
                atmoMat.setSpecularColor(Color.rgb(121, 170, 255, 0.28));
                atmoMat.setSpecularPower(14);
                atmosphereRim.setMaterial(atmoMat);
                atmosphereRim.setTranslateX(210);
                atmosphereRim.setTranslateY(810);
                atmosphereRim.setTranslateZ(660);

                earthLayer.getChildren().addAll(earthSphere, atmosphereRim);
            }

            // =========================================================================
            // LAYER 3: DETAILED SCIENTIFIC EARTH-OBSERVATION SPACECRAFT
            // =========================================================================
            Group spacecraft = new Group();

            // 1. Octagonal Spacecraft Bus Core + Structural Framework + Thermal Radiators
            Cylinder busOctagon = new Cylinder(43, 84, 8);
            busOctagon.setMaterial(goldFoil);
            spacecraft.getChildren().add(busOctagon);

            Cylinder lowerPropulsionModule = new Cylinder(40, 22, 12);
            lowerPropulsionModule.setMaterial(titanium);
            lowerPropulsionModule.setTranslateY(53);

            Cylinder upperAvionicsDeck = new Cylinder(45, 11, 8);
            upperAvionicsDeck.setMaterial(darkCarbon);
            upperAvionicsDeck.setTranslateY(-47);

            Cylinder avionicsCollar = new Cylinder(42, 6, 8);
            avionicsCollar.setMaterial(aluminum);
            avionicsCollar.setTranslateY(-55);

            Cylinder mainThrusterBell = new Cylinder(13, 20, 20);
            mainThrusterBell.setMaterial(darkCarbon);
            mainThrusterBell.setTranslateY(72);

            spacecraft.getChildren().addAll(
                    lowerPropulsionModule, upperAvionicsDeck, avionicsCollar, mainThrusterBell);

            // Structural corner longerons + radiator louvers on bus flanks
            for (int i = 0; i < 4; i++) {
                double angle = Math.toRadians(45 + i * 90);
                Box longeron = new Box(6, 94, 6);
                longeron.setMaterial(titanium);
                longeron.setTranslateX(Math.cos(angle) * 41);
                longeron.setTranslateZ(Math.sin(angle) * 41);
                longeron.setRotationAxis(Rotate.Y_AXIS);
                longeron.setRotate(45 + i * 90);
                spacecraft.getChildren().add(longeron);
            }

            // Thermal control radiator louver plates (dorsal + aft faces)
            Box aftRadiator = new Box(38, 34, 4);
            aftRadiator.setMaterial(radiatorSilver);
            aftRadiator.setTranslateZ(42);
            aftRadiator.setTranslateY(8);

            Box sideInstrumentPanel = new Box(4, 30, 34);
            sideInstrumentPanel.setMaterial(radiatorSilver);
            sideInstrumentPanel.setTranslateX(42);
            sideInstrumentPanel.setTranslateY(-8);
            spacecraft.getChildren().addAll(aftRadiator, sideInstrumentPanel);

            // Four RCS attitude thruster quads around propulsion collar
            for (int[] corner : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                Box rcsPod = new Box(7, 7, 7);
                rcsPod.setMaterial(titanium);
                rcsPod.setTranslateX(corner[0] * 34);
                rcsPod.setTranslateY(54);
                rcsPod.setTranslateZ(corner[1] * 34);

                Cylinder rcsNozzle = new Cylinder(2.2, 6, 10);
                rcsNozzle.setMaterial(aluminum);
                rcsNozzle.setRotationAxis(Rotate.Z_AXIS);
                rcsNozzle.setRotate(corner[0] * 45);
                rcsNozzle.setTranslateX(corner[0] * 38);
                rcsNozzle.setTranslateY(56);
                rcsNozzle.setTranslateZ(corner[1] * 38);

                spacecraft.getChildren().addAll(rcsPod, rcsNozzle);
            }

            // 2. Multi-Spectral Earth-Observation Optical Telescope & Sensors (-Z face)
            Group payloadBay = new Group();
            Box opticalBench = new Box(44, 42, 22);
            opticalBench.setMaterial(darkCarbon);
            opticalBench.setTranslateZ(-48);
            opticalBench.setTranslateY(-5);

            Cylinder opticalMountingRing = new Cylinder(18, 6, 28);
            opticalMountingRing.setMaterial(titanium);
            opticalMountingRing.setRotationAxis(Rotate.X_AXIS);
            opticalMountingRing.setRotate(90);
            opticalMountingRing.setTranslateZ(-58);
            opticalMountingRing.setTranslateY(-5);

            Cylinder telescopeBarrel = new Cylinder(15, 28, 28);
            telescopeBarrel.setMaterial(aluminum);
            telescopeBarrel.setRotationAxis(Rotate.X_AXIS);
            telescopeBarrel.setRotate(90);
            telescopeBarrel.setTranslateZ(-71);
            telescopeBarrel.setTranslateY(-5);

            Cylinder sunshadeHood = new Cylinder(17.5, 11, 28);
            sunshadeHood.setMaterial(darkCarbon);
            sunshadeHood.setRotationAxis(Rotate.X_AXIS);
            sunshadeHood.setRotate(90);
            sunshadeHood.setTranslateZ(-86);
            sunshadeHood.setTranslateY(-5);

            Cylinder objectiveLens = new Cylinder(12.5, 3, 28);
            objectiveLens.setMaterial(opticsLens);
            objectiveLens.setRotationAxis(Rotate.X_AXIS);
            objectiveLens.setRotate(90);
            objectiveLens.setTranslateZ(-84);
            objectiveLens.setTranslateY(-5);

            // Dual Star Tracker Optical Heads (upper avionics forward corners)
            for (int sx : new int[]{-1, 1}) {
                Cylinder trackerTube = new Cylinder(4.5, 17, 14);
                trackerTube.setMaterial(titanium);
                trackerTube.setRotationAxis(Rotate.X_AXIS);
                trackerTube.setRotate(sx == -1 ? 52 : 60);
                trackerTube.setTranslateX(sx * 22);
                trackerTube.setTranslateY(-61);
                trackerTube.setTranslateZ(-18);
                payloadBay.getChildren().add(trackerTube);
            }

            // Deployable Magnetometer Scientific Boom (+Z aft-lower)
            Cylinder magBaseBracket = new Cylinder(5, 8, 12);
            magBaseBracket.setMaterial(titanium);
            magBaseBracket.setTranslateX(14);
            magBaseBracket.setTranslateY(32);
            magBaseBracket.setTranslateZ(44);

            Cylinder magBoom = new Cylinder(1.8, 62, 10);
            magBoom.setMaterial(titanium);
            magBoom.setRotationAxis(Rotate.X_AXIS);
            magBoom.setRotate(68);
            magBoom.setTranslateX(14);
            magBoom.setTranslateY(38);
            magBoom.setTranslateZ(74);

            Sphere fluxgateSensor = new Sphere(5.2);
            fluxgateSensor.setMaterial(goldFoil);
            fluxgateSensor.setTranslateX(14);
            fluxgateSensor.setTranslateY(44);
            fluxgateSensor.setTranslateZ(103);

            payloadBay.getChildren().addAll(
                    opticalBench, opticalMountingRing, telescopeBarrel, sunshadeHood,
                    objectiveLens, magBaseBracket, magBoom, fluxgateSensor);
            spacecraft.getChildren().add(payloadBay);

            // 3. Gimbaled Parabolic High-Gain Antenna with Tripod Struts (upper deck)
            Group antennaGroup = new Group();
            Cylinder gimbalPedestal = new Cylinder(5, 12, 14);
            gimbalPedestal.setMaterial(titanium);
            gimbalPedestal.setTranslateY(-61);

            Cylinder antennaMast = new Cylinder(2.8, 24, 12);
            antennaMast.setMaterial(aluminum);
            antennaMast.setTranslateY(-74);

            MeshView parabolicDish = createParabolicDish(36, 10.5, 36, 12);
            parabolicDish.setMaterial(dishComposite);
            parabolicDish.setTranslateY(-88);
            parabolicDish.setRotationAxis(Rotate.X_AXIS);
            parabolicDish.setRotate(-24);

            // Tripod support struts converging on feed horn
            for (double strutAngle : new double[]{0, 120, 240}) {
                double rad = Math.toRadians(strutAngle);
                Cylinder strut = new Cylinder(1.1, 28, 8);
                strut.setMaterial(titanium);
                strut.setTranslateX(Math.cos(rad) * 14.0);
                strut.setTranslateY(-99);
                strut.setTranslateZ(-6 + Math.sin(rad) * 14.0);
                strut.setRotationAxis(Rotate.Z_AXIS);
                strut.setRotate(Math.cos(rad) * 28);
                antennaGroup.getChildren().add(strut);
            }

            Cylinder feedHorn = new Cylinder(2.2, 22, 12);
            feedHorn.setMaterial(darkCarbon);
            feedHorn.setTranslateY(-99);
            feedHorn.setTranslateZ(-8);
            feedHorn.setRotationAxis(Rotate.X_AXIS);
            feedHorn.setRotate(-24);

            Sphere subReflector = new Sphere(4.0);
            subReflector.setMaterial(aluminum);
            subReflector.setTranslateY(-109);
            subReflector.setTranslateZ(-13);

            // S-band telemetry helical antenna whip
            Cylinder sBandWhip = new Cylinder(1.5, 42, 10);
            sBandWhip.setMaterial(aluminum);
            sBandWhip.setTranslateX(26);
            sBandWhip.setTranslateY(-75);
            sBandWhip.setTranslateZ(12);
            sBandWhip.setRotationAxis(Rotate.Z_AXIS);
            sBandWhip.setRotate(14);

            antennaGroup.getChildren().addAll(
                    gimbalPedestal, antennaMast, parabolicDish, feedHorn, subReflector, sBandWhip);
            spacecraft.getChildren().add(antennaGroup);

            // 4. Dual Deployed Solar Array Wings (SADA + V-Yoke Truss + 3 Panels per Wing)
            spacecraft.getChildren().add(createSolarWing(-1, solarCell, titanium, aluminum, darkCarbon));
            spacecraft.getChildren().add(createSolarWing(1, solarCell, titanium, aluminum, darkCarbon));

            spacecraft.setScaleX(scaleFactor);
            spacecraft.setScaleY(scaleFactor);
            spacecraft.setScaleZ(scaleFactor);

            Rotate yawRotate = new Rotate(-32, Rotate.Y_AXIS);
            Rotate pitchRotate = new Rotate(15, Rotate.X_AXIS);
            Rotate rollRotate = new Rotate(-7, Rotate.Z_AXIS);
            spacecraft.getTransforms().addAll(pitchRotate, yawRotate, rollRotate);

            // =========================================================================
            // LAYER 4: BALANCED SOLAR LIGHTING & PERSPECTIVE CAMERA
            // =========================================================================
            AmbientLight ambient = new AmbientLight(Color.web("#202D44"));

            PointLight sunLight = new PointLight(Color.web("#FFF5E4"));
            sunLight.setTranslateX(-460);
            sunLight.setTranslateY(-280);
            sunLight.setTranslateZ(-480);

            PointLight earthAlbedo = new PointLight(Color.web("#2E64C2"));
            earthAlbedo.setTranslateX(220);
            earthAlbedo.setTranslateY(380);
            earthAlbedo.setTranslateZ(-120);

            PointLight rimLight = new PointLight(Color.web("#6B93D6"));
            rimLight.setTranslateX(340);
            rimLight.setTranslateY(-220);
            rimLight.setTranslateZ(220);

            Group sceneRoot = new Group(starsLayer, earthLayer, spacecraft, ambient, sunLight, earthAlbedo, rimLight);

            PerspectiveCamera camera = new PerspectiveCamera(true);
            camera.setFieldOfView(30);
            camera.setNearClip(0.1);
            camera.setFarClip(3600);
            camera.setTranslateZ(-860);

            SubScene subScene = new SubScene(sceneRoot, width, height, true, SceneAntialiasing.BALANCED);
            subScene.setFill(Color.TRANSPARENT);
            subScene.setCamera(camera);

            StackPane host = new StackPane(subScene);
            host.setPrefSize(width, height);
            host.setMinSize(180, 140);
            subScene.widthProperty().bind(host.widthProperty());
            subScene.heightProperty().bind(host.heightProperty());

            final double[] targetMouseX = {0.0};
            final double[] targetMouseY = {0.0};
            final double[] currentMouseX = {0.0};
            final double[] currentMouseY = {0.0};

            if (interactive && !reducedMotion) {
                host.setOnMouseMoved(e -> {
                    double nx = (e.getX() / Math.max(1.0, host.getWidth())) - 0.5;
                    double ny = (e.getY() / Math.max(1.0, host.getHeight())) - 0.5;
                    targetMouseX[0] = Math.max(-0.5, Math.min(0.5, nx));
                    targetMouseY[0] = Math.max(-0.5, Math.min(0.5, ny));
                });
                host.setOnMouseExited(e -> {
                    targetMouseX[0] = 0.0;
                    targetMouseY[0] = 0.0;
                });
            }

            final boolean motionReduced = reducedMotion;
            AnimationTimer orbitalTimer = new AnimationTimer() {
                private long startNs = -1L;

                @Override
                public void handle(long now) {
                    if (motionReduced || !host.isVisible()) {
                        return;
                    }
                    if (startNs < 0) {
                        startNs = now;
                    }
                    double t = (now - startNs) / 1_000_000_000.0;

                    // Damped smooth return/tracking on mouse interaction
                    currentMouseX[0] += (targetMouseX[0] - currentMouseX[0]) * 0.04;
                    currentMouseY[0] += (targetMouseY[0] - currentMouseY[0]) * 0.04;

                    // 1. Spacecraft (~58s per revolution = 6.2 deg/s) + gentle orbital arc
                    yawRotate.setAngle(-32.0 + (t * 6.2) + (currentMouseX[0] * 22.0));
                    pitchRotate.setAngle(15.0 + Math.sin(t * 0.19) * 2.2 - (currentMouseY[0] * 14.0));
                    rollRotate.setAngle(-7.0 + Math.cos(t * 0.14) * 1.4);
                    spacecraft.setTranslateX(Math.sin(t * 0.13) * 8.0);
                    spacecraft.setTranslateY((showEarthAndStars ? -6.0 : 0.0) + Math.cos(t * 0.17) * 5.5);

                    // 2. Distant Earth & sparse twinkling stars
                    if (showEarthAndStars) {
                        earthSpin.setAngle(14.0 + t * 0.25);
                        earthLayer.setTranslateX(-currentMouseX[0] * 8.0);
                        earthLayer.setTranslateY(-currentMouseY[0] * 5.0);
                        starsLayer.setTranslateX(-currentMouseX[0] * 3.5);
                        starsLayer.setTranslateY(-currentMouseY[0] * 2.5);

                        for (int i = 0; i < animatedStars.size(); i++) {
                            StarNode sn = animatedStars.get(i);
                            double pulse = 0.90 + 0.14 * Math.sin(t * sn.freq + sn.phase);
                            sn.star.setScaleX(pulse);
                            sn.star.setScaleY(pulse);
                        }
                    }

                    // 3. Controlled subtle camera drift
                    camera.setTranslateX(Math.sin(t * 0.10) * 5.5 + currentMouseX[0] * 12.0);
                    camera.setTranslateY(Math.cos(t * 0.08) * 4.0 + currentMouseY[0] * 8.0);
                    camera.setTranslateZ(-860.0 + Math.sin(t * 0.12) * 10.0);
                }
            };

            if (!motionReduced) {
                orbitalTimer.start();
            }

            host.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene == null) {
                    orbitalTimer.stop();
                    return;
                }
                if (!motionReduced) {
                    orbitalTimer.start();
                }
                newScene.windowProperty().addListener((wObs, oldWin, newWin) ->
                        attachWindowPauseListener(newWin, orbitalTimer, motionReduced));
                attachWindowPauseListener(newScene.getWindow(), orbitalTimer, motionReduced);
            });

            return host;
        }

        private static void attachWindowPauseListener(Window window, AnimationTimer timer, boolean reducedMotion) {
            if (reducedMotion || !(window instanceof Stage stage)) {
                return;
            }
            stage.iconifiedProperty().addListener((obs, wasIconified, isIconified) -> {
                if (Boolean.TRUE.equals(isIconified)) {
                    timer.stop();
                } else {
                    timer.start();
                }
            });
        }

        private static Group createSolarWing(int side, PhongMaterial solarCell,
                                             PhongMaterial titanium, PhongMaterial aluminum, PhongMaterial darkCarbon) {
            Group wing = new Group();

            // SADA Rotary Drive Housing
            Cylinder sadaMotor = new Cylinder(6.5, 16, 16);
            sadaMotor.setMaterial(titanium);
            sadaMotor.setRotationAxis(Rotate.Z_AXIS);
            sadaMotor.setRotate(90);
            sadaMotor.setTranslateX(side * 46);

            // V-shaped triangular deployment yoke truss struts
            for (int zSign : new int[]{-1, 1}) {
                Cylinder yokeLeg = new Cylinder(2.0, 34, 10);
                yokeLeg.setMaterial(aluminum);
                yokeLeg.setRotationAxis(Rotate.Y_AXIS);
                yokeLeg.setRotate(zSign * side * -32);
                yokeLeg.setTranslateX(side * 64);
                yokeLeg.setTranslateZ(zSign * 14);

                Cylinder yokeBar = new Cylinder(1.8, 34, 10);
                yokeBar.setMaterial(aluminum);
                yokeBar.setRotationAxis(Rotate.Z_AXIS);
                yokeBar.setRotate(90);
                yokeBar.setTranslateX(side * 63);
                yokeBar.setTranslateZ(zSign * 14);
                wing.getChildren().addAll(yokeLeg, yokeBar);
            }

            // Cross-beam at wing root
            Box rootSpar = new Box(6, 5, 52);
            rootSpar.setMaterial(titanium);
            rootSpar.setTranslateX(side * 79);

            // Three articulated slender photovoltaic panel segments per wing
            for (int seg = 0; seg < 3; seg++) {
                double centerX = side * (116 + seg * 72);

                // Aluminum outer bezel frame
                Box frame = new Box(68, 2.8, 60);
                frame.setMaterial(titanium);
                frame.setTranslateX(centerX);

                // Graphite honeycomb substrate backing
                Box backing = new Box(64, 3.1, 56);
                backing.setMaterial(darkCarbon);
                backing.setTranslateX(centerX);

                // Silicon photovoltaic cell blanket top
                Box cellsFront = new Box(62, 1.4, 54);
                cellsFront.setMaterial(solarCell);
                cellsFront.setTranslateX(centerX);
                cellsFront.setTranslateY(-2.0);

                // Inter-panel spring hinge knuckles
                Box hinge = new Box(6, 4.5, 42);
                hinge.setMaterial(aluminum);
                hinge.setTranslateX(side * (81 + seg * 72));

                wing.getChildren().addAll(frame, backing, cellsFront, hinge);
            }

            wing.getChildren().addAll(sadaMotor, rootSpar);
            wing.setRotationAxis(Rotate.X_AXIS);
            wing.setRotate(21);
            return wing;
        }

        private static MeshView createParabolicDish(double radius, double depth, int radialSegs, int rings) {
            TriangleMesh mesh = new TriangleMesh();
            mesh.getTexCoords().addAll(0f, 0f);

            mesh.getPoints().addAll(0f, 0f, 0f);
            for (int r = 1; r <= rings; r++) {
                double frac = (double) r / rings;
                double rad = radius * frac;
                double y = -depth * (frac * frac);
                for (int a = 0; a < radialSegs; a++) {
                    double theta = 2.0 * Math.PI * a / radialSegs;
                    float x = (float) (rad * Math.cos(theta));
                    float z = (float) (rad * Math.sin(theta));
                    mesh.getPoints().addAll(x, (float) y, z);
                }
            }

            for (int a = 0; a < radialSegs; a++) {
                int next = (a + 1) % radialSegs;
                mesh.getFaces().addAll(0, 0, 1 + next, 0, 1 + a, 0);
            }

            for (int r = 1; r < rings; r++) {
                int innerStart = 1 + (r - 1) * radialSegs;
                int outerStart = 1 + r * radialSegs;
                for (int a = 0; a < radialSegs; a++) {
                    int next = (a + 1) % radialSegs;
                    int i0 = innerStart + a;
                    int i1 = innerStart + next;
                    int o0 = outerStart + a;
                    int o1 = outerStart + next;
                    mesh.getFaces().addAll(i0, 0, i1, 0, o1, 0);
                    mesh.getFaces().addAll(i0, 0, o1, 0, o0, 0);
                }
            }

            MeshView view = new MeshView(mesh);
            view.setCullFace(CullFace.NONE);
            return view;
        }

        private static PhongMaterial createEarthSurfaceMaterial() {
            int w = 256;
            int h = 128;
            WritableImage img = new WritableImage(w, h);
            PixelWriter pw = img.getPixelWriter();
            for (int y = 0; y < h; y++) {
                double lat = (double) y / h * Math.PI;
                for (int x = 0; x < w; x++) {
                    double lon = (double) x / w * Math.PI * 2.0;
                    double continentNoise = Math.sin(lon * 2.4 + Math.cos(lat * 3.1))
                            + 0.65 * Math.cos(lon * 4.7 - lat * 2.2)
                            + 0.35 * Math.sin(lat * 6.0 + lon * 1.9);
                    double cloudBand = Math.sin(lon * 3.8 + lat * 7.2) * Math.cos(lat * 4.5);

                    Color base;
                    if (continentNoise > 0.65) {
                        base = Color.web("#0E2644");
                    } else if (continentNoise > 0.40) {
                        base = Color.web("#0A1D36");
                    } else {
                        base = Color.web("#051020");
                    }

                    if (cloudBand > 0.62) {
                        base = base.interpolate(Color.web("#79AAFF"), 0.16);
                    }
                    pw.setColor(x, y, base);
                }
            }
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(img);
            mat.setSpecularColor(Color.web("#2B5FB8"));
            mat.setSpecularPower(18);
            return mat;
        }

        private static PhongMaterial createGoldMliMaterial() {
            WritableImage img = new WritableImage(64, 64);
            PixelWriter pw = img.getPixelWriter();
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    boolean seam = (x % 16 == 0) || (y % 16 == 0);
                    double ripple = Math.sin(x * 0.45 + y * 0.35) * 0.08;
                    Color c = seam
                            ? Color.color(0.55, 0.39, 0.13)
                            : Color.color(
                            clamp(0.79 + ripple),
                            clamp(0.59 + ripple * 0.8),
                            clamp(0.21 + ripple * 0.4));
                    pw.setColor(x, y, c);
                }
            }
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(img);
            mat.setSpecularColor(Color.web("#FDE68A"));
            mat.setSpecularPower(46);
            return mat;
        }

        private static PhongMaterial createRadiatorMaterial() {
            WritableImage img = new WritableImage(32, 32);
            PixelWriter pw = img.getPixelWriter();
            for (int y = 0; y < 32; y++) {
                boolean groove = (y % 4 == 0);
                for (int x = 0; x < 32; x++) {
                    pw.setColor(x, y, groove ? Color.web("#5B6B82") : Color.web("#A8B7CC"));
                }
            }
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(img);
            mat.setSpecularColor(Color.web("#E6EEFC"));
            mat.setSpecularPower(50);
            return mat;
        }

        private static PhongMaterial createSolarArrayMaterial() {
            WritableImage img = new WritableImage(128, 96);
            PixelWriter pw = img.getPixelWriter();
            for (int y = 0; y < 96; y++) {
                for (int x = 0; x < 128; x++) {
                    boolean cellBorder = (x % 16 == 0) || (y % 24 == 0);
                    boolean busBar = (x % 16 == 8) || (y % 24 == 12);
                    if (cellBorder) {
                        pw.setColor(x, y, Color.web("#8B9DB8"));
                    } else if (busBar) {
                        pw.setColor(x, y, Color.web("#254E8C"));
                    } else {
                        pw.setColor(x, y, Color.web("#0A1933"));
                    }
                }
            }
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(img);
            mat.setSpecularColor(Color.web("#438BFF"));
            mat.setSpecularPower(72);
            return mat;
        }

        private static PhongMaterial createTitaniumMaterial() {
            PhongMaterial mat = new PhongMaterial(Color.web("#8C9AB0"));
            mat.setSpecularColor(Color.web("#DCE6F7"));
            mat.setSpecularPower(54);
            return mat;
        }

        private static PhongMaterial createAluminumMaterial() {
            PhongMaterial mat = new PhongMaterial(Color.web("#B0BDD2"));
            mat.setSpecularColor(Color.web("#F2F5FC"));
            mat.setSpecularPower(62);
            return mat;
        }

        private static PhongMaterial createCarbonMaterial() {
            PhongMaterial mat = new PhongMaterial(Color.web("#141D2E"));
            mat.setSpecularColor(Color.web("#3D5173"));
            mat.setSpecularPower(28);
            return mat;
        }

        private static PhongMaterial createCompositeDishMaterial() {
            PhongMaterial mat = new PhongMaterial(Color.web("#D4DCE8"));
            mat.setSpecularColor(Color.web("#FFFFFF"));
            mat.setSpecularPower(48);
            return mat;
        }

        private static PhongMaterial createOpticsMaterial() {
            PhongMaterial mat = new PhongMaterial(Color.web("#0C2545"));
            mat.setSpecularColor(Color.web("#58A6F5"));
            mat.setSpecularPower(96);
            return mat;
        }

        private static double clamp(double v) {
            return Math.max(0.0, Math.min(1.0, v));
        }

        private static Node createVectorFallbackSpacecraft(double width, double height, boolean showEarthAndStars) {
            double cx = width / 2.0;
            double cy = height / 2.0;
            Group g = new Group();

            if (showEarthAndStars) {
                Random rng = new Random(99L);
                for (int i = 0; i < 24; i++) {
                    Circle star = new Circle(rng.nextDouble() * width, rng.nextDouble() * height, 1.0,
                            Color.web("#A5B5CE", 0.42));
                    g.getChildren().add(star);
                }
                Arc earthArc = new Arc(cx + 80, height + 210, 360, 240, 45, 95);
                earthArc.setType(ArcType.OPEN);
                earthArc.setFill(new RadialGradient(0, 0, 0.5, 0.2, 0.8, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#0A1D36")),
                        new Stop(1, Color.web("#070B14"))));
                earthArc.setStroke(Color.web("#357CF6", 0.35));
                earthArc.setStrokeWidth(1.8);
                g.getChildren().add(earthArc);
            }

            Rectangle leftWing = new Rectangle(cx - 140, cy - 20, 92, 40);
            leftWing.setArcWidth(4);
            leftWing.setArcHeight(4);
            leftWing.setFill(Color.web("#0A1933"));
            leftWing.setStroke(Color.web("#8B9DB8"));

            Rectangle rightWing = new Rectangle(cx + 48, cy - 20, 92, 40);
            rightWing.setArcWidth(4);
            rightWing.setArcHeight(4);
            rightWing.setFill(Color.web("#0A1933"));
            rightWing.setStroke(Color.web("#8B9DB8"));

            Line truss = new Line(cx - 48, cy, cx + 48, cy);
            truss.setStroke(Color.web("#8C9AB0"));
            truss.setStrokeWidth(4);

            Rectangle bus = new Rectangle(cx - 26, cy - 32, 52, 64);
            bus.setArcWidth(8);
            bus.setArcHeight(8);
            bus.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#D1A347")),
                    new Stop(1, Color.web("#8E681E"))));
            bus.setStroke(Color.web("#8C9AB0"));
            bus.setStrokeWidth(2);

            Polygon dish = new Polygon(cx - 20, cy - 40, cx + 20, cy - 40, cx, cy - 54);
            dish.setFill(Color.web("#D4DCE8"));
            dish.setStroke(Color.web("#8C9AB0"));

            Circle lens = new Circle(cx, cy + 8, 8.5, Color.web("#0C2545"));
            lens.setStroke(Color.web("#58A6F5"));
            lens.setStrokeWidth(2);

            g.getChildren().addAll(leftWing, rightWing, truss, bus, dish, lens);
            StackPane fallback = new StackPane(g);
            fallback.setPrefSize(width, height);
            return fallback;
        }
    }
}


