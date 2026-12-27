package com.equipmentcare.util;

/**
 * Shared visual tokens for the EquipmentCare JavaFX interface.
 */
public final class UiPalette {

    private UiPalette() {
    }

    public static final String BRAND_GREEN = "#087A34";
    public static final String ACTION_GREEN = "#0A8F3D";
    public static final String HOVER_GREEN = "#12A94B";
    public static final String DEEP_GREEN = "#045523";
    public static final String WORKSPACE = "#F5FBF7";
    public static final String SURFACE = "#FFFFFF";
    public static final String MINT_SURFACE = "#EAF8EE";
    public static final String TEXT_PRIMARY = "#163B27";
    public static final String TEXT_MUTED = "#648171";
    public static final String BORDER = "#D6EBDD";
    public static final String WARNING = "#B88C4A";
    public static final String DANGER = "#C46565";

    /**
     * Returns whether the supplied value belongs to the brand color family.
     */
    public static boolean isBrandColor(String color) {
        return color != null && (BRAND_GREEN.equalsIgnoreCase(color)
                || ACTION_GREEN.equalsIgnoreCase(color)
                || HOVER_GREEN.equalsIgnoreCase(color)
                || DEEP_GREEN.equalsIgnoreCase(color));
    }

    public static String actionColor(boolean emphasized) {
        return emphasized ? ACTION_GREEN : BRAND_GREEN;
    }

    public static String borderColor() {
        return BORDER;
    }
}
