package com.equipmentcare.util;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

import java.util.prefs.Preferences;

/**
 * Owns the application-wide visual mode. The choice is persisted per user so the
 * workspace feels consistent between launches.
 */
public final class ThemeManager {
    private static final String LIGHT_CLASS = "theme-light";
    private static final String THEME_KEY = "theme-v2";
    private static final Preferences STORE = Preferences.userNodeForPackage(ThemeManager.class);

    private ThemeManager() {
    }

    public static boolean isLight() {
        return "light".equalsIgnoreCase(STORE.get(THEME_KEY, "light"));
    }

    public static void apply(Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }
        scene.getRoot().getStyleClass().remove(LIGHT_CLASS);
        if (isLight()) {
            scene.getRoot().getStyleClass().add(LIGHT_CLASS);
        }
    }

    public static void toggle(Scene scene) {
        STORE.put(THEME_KEY, isLight() ? "dark" : "light");
        apply(scene);
    }

    public static void configureToggle(Button button, Scene scene) {
        if (button == null) {
            return;
        }
        boolean light = isLight();
        button.setGraphic(IconSystem.create(light ? IconSystem.Icon.SUN : IconSystem.Icon.MOON,
                14, light ? "#FFC928" : "#F5F3EC"));
        button.setText(light ? "Light" : "Dark");
        button.setTooltip(new Tooltip(isLight()
                ? "Switch to dark mode"
                : "Switch to light mode"));
    }
}
