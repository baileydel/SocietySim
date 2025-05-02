package com.example.societysim.rendering;

import org.joml.Vector4f;

/**
 * Defines constants for UI rendering to ensure consistency across the application.
 * This includes colors, sizes, and padding values.
 */
public class UIConstants {
    // UI element sizes
    public static final float TEXT_SCALE = 0.5f;
    public static final float TEXT_LINE_HEIGHT = 20.0f;
    public static final float SECTION_HEADER_SCALE = 0.6f;
    public static final float TITLE_SCALE = 0.7f;
    
    // Spacing and positioning
    public static final float PANEL_PADDING = 10.0f;
    public static final float TEXT_LEFT_MARGIN = 15.0f;
    public static final float LINE_SPACING = 2.0f;
    public static final float SECTION_SPACING = 15.0f;
    
    // Standard panel widths
    public static final float INFO_PANEL_WIDTH = 300.0f;
    public static final float VILLAGER_PANEL_WIDTH = 280.0f;
    public static final float BUILDING_PANEL_WIDTH = 230.0f;
    public static final float VILLAGE_PANEL_WIDTH = 200.0f;
    
    // Colors
    public static final Vector4f PANEL_COLOR = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
    public static final Vector4f PANEL_LIGHT_COLOR = new Vector4f(0.2f, 0.2f, 0.2f, 0.6f);
    
    public static final Vector4f TEXT_COLOR_WHITE = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    public static final Vector4f TEXT_COLOR_LIGHT_GRAY = new Vector4f(0.75f, 0.75f, 0.75f, 1.0f);
    public static final Vector4f TEXT_COLOR_GOLD = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
    public static final Vector4f TEXT_COLOR_GREEN = new Vector4f(0.5f, 1.0f, 0.5f, 1.0f);
    public static final Vector4f TEXT_COLOR_BLUE = new Vector4f(0.5f, 0.7f, 1.0f, 1.0f);
    
    // Progress bars
    public static final Vector4f PROGRESS_BAR_BG_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
    public static final Vector4f PROGRESS_BAR_FILL_COLOR = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
    public static final float PROGRESS_BAR_HEIGHT = 10.0f;
    
    // Status colors
    public static final Vector4f STATUS_READY = new Vector4f(0.0f, 0.8f, 0.0f, 1.0f);
    public static final Vector4f STATUS_WARNING = new Vector4f(0.8f, 0.8f, 0.0f, 1.0f);
    public static final Vector4f STATUS_DANGER = new Vector4f(0.8f, 0.0f, 0.0f, 1.0f);
    
    // Farm-specific colors
    public static final Vector4f FARM_READY_COLOR = new Vector4f(0.85f, 0.65f, 0.13f, 1.0f);
    public static final Vector4f FARM_GROWING_COLOR = new Vector4f(0.0f, 0.5f, 0.0f, 1.0f);
    public static final Vector4f FARM_EMPTY_COLOR = new Vector4f(0.5f, 0.35f, 0.05f, 1.0f);
    
    // Selection colors
    public static final Vector4f SELECTION_COLOR = new Vector4f(0.0f, 1.0f, 1.0f, 1.0f);
    
    // Tooltip colors
    public static final Vector4f TOOLTIP_BG_COLOR = new Vector4f(0.0f, 0.0f, 0.0f, 0.8f);
    public static final Vector4f TOOLTIP_TITLE_COLOR = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
    public static final Vector4f TOOLTIP_TEXT_COLOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    
    /**
     * Gets a color for a stat value based on thresholds.
     * 
     * @param value the stat value (0-100)
     * @param lowThreshold threshold for low values
     * @param highThreshold threshold for high values
     * @param lowIsGood whether low values are good (true) or bad (false)
     * @return color based on the value
     */
    public static Vector4f getStatColor(float value, float lowThreshold, float highThreshold, boolean lowIsGood) {
        if (lowIsGood) {
            if (value <= lowThreshold) {
                return STATUS_READY;
            } else if (value <= highThreshold) {
                return STATUS_WARNING;
            } else {
                return STATUS_DANGER;
            }
        } else {
            if (value <= lowThreshold) {
                return STATUS_DANGER;
            } else if (value <= highThreshold) {
                return STATUS_WARNING;
            } else {
                return STATUS_READY;
            }
        }
    }
    
    /**
     * Gets a color for health stat.
     * 
     * @param health health value (0-100)
     * @return color based on health
     */
    public static Vector4f getHealthColor(float health) {
        return getStatColor(health, 30.0f, 70.0f, false);
    }
    
    /**
     * Gets a color for hunger stat.
     * 
     * @param hunger hunger value (0-100)
     * @return color based on hunger
     */
    public static Vector4f getHungerColor(float hunger) {
        return getStatColor(hunger, 30.0f, 70.0f, true);
    }
    
    /**
     * Gets a color for stamina stat.
     * 
     * @param stamina stamina value (0-100)
     * @return color based on stamina
     */
    public static Vector4f getStaminaColor(float stamina) {
        return getStatColor(stamina, 30.0f, 70.0f, false);
    }
    
    /**
     * Gets a color for happiness stat.
     * 
     * @param happiness happiness value (0-100)
     * @return color based on happiness
     */
    public static Vector4f getHappinessColor(float happiness) {
        return getStatColor(happiness, 30.0f, 70.0f, false);
    }
}