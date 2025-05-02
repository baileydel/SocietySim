package com.example.societysim.ui;

import com.example.societysim.CalendarSystem;
import com.example.societysim.GameWorld;
import com.example.societysim.Tooltip;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.entity.Villager;
import com.example.societysim.rendering.UIRenderer;
import org.joml.Vector4f;

/**
 * Manages all UI-related functionality, including selection state,
 * tooltips, and UI rendering. This centralizes UI logic to follow DRY principles.
 */
public class UIManager {
    // Rendering
    private final UIRenderer uiRenderer;
    private final Camera camera;
    private final GameWorld gameWorld;
    
    // Window dimensions
    private int windowWidth;
    private int windowHeight;
    
    // Selection state
    private Village selectedVillage = null;
    private Villager selectedVillager = null;
    private Building selectedBuilding = null;
    
    // Current tooltip
    private Tooltip currentTooltip = null;
    private Tooltip dragTooltip = null;
    
    // Navigation help
    private boolean showNavigationHelp = true;
    private long navigationHelpTimer = 0;
    private static final long NAVIGATION_HELP_DURATION = 5000; // 5 seconds
    
    // Farm task modes
    public enum FarmTaskMode {
        AUTO,        // Automatically choose plant or harvest
        PLANT_ONLY,  // Only plant seeds
        HARVEST_ONLY // Only harvest produce
    }
    
    private FarmTaskMode currentFarmTaskMode = FarmTaskMode.AUTO;
    
    /**
     * Creates a new UI manager.
     *
     * @param windowWidth initial window width
     * @param windowHeight initial window height
     * @param camera the camera instance for coordinate transforms
     * @param gameWorld the game world for entity references
     */
    public UIManager(int windowWidth, int windowHeight, Camera camera, GameWorld gameWorld) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        this.camera = camera;
        this.gameWorld = gameWorld;
        
        // Create UI renderer
        this.uiRenderer = new UIRenderer(windowWidth, windowHeight);
        
        // Initialize navigation help timer
        navigationHelpTimer = System.currentTimeMillis();
    }
    
    /**
     * Updates the window dimensions when resized.
     *
     * @param width new window width
     * @param height new window height
     */
    public void updateWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
        if (uiRenderer != null) {
            uiRenderer.updateWindowSize(width, height);
        }
    }
    
    /**
     * Toggles the navigation help display.
     */
    public void toggleNavigationHelp() {
        showNavigationHelp = !showNavigationHelp;
        if (showNavigationHelp) {
            navigationHelpTimer = System.currentTimeMillis();
        }
    }
    
    /**
     * Updates the UI state, checking timers and other time-based UI elements.
     */
    public void update() {
        // Check if we should hide navigation help after timeout
        if (showNavigationHelp && System.currentTimeMillis() - navigationHelpTimer > NAVIGATION_HELP_DURATION) {
            showNavigationHelp = false;
        }
    }
    
    /**
     * Renders all UI elements.
     *
     * @param calendar the calendar system for time display
     * @param fps current frames per second
     * @param tps current ticks per second
     */
    public void render(CalendarSystem calendar, double fps, double tps) {
        // Get the current tooltip
        Tooltip tooltip = dragTooltip != null ? dragTooltip : currentTooltip;
        
        // Override tooltip with navigation help if it's active
        if (showNavigationHelp) {
            tooltip = createNavigationHelpTooltip();
        }
        
        // Render UI elements
        uiRenderer.render(
            calendar,
            fps,
            tps,
            selectedVillager,
            selectedBuilding,
            selectedVillage,
            tooltip
        );
    }
    
    /**
     * Creates the navigation help tooltip.
     *
     * @return a tooltip with navigation instructions
     */
    private Tooltip createNavigationHelpTooltip() {
        Tooltip helpTooltip = new Tooltip(windowWidth / 2 - 150, 70);
        helpTooltip.addLine("Navigation Controls:");
        helpTooltip.addLine("• Middle Mouse Button: Drag to pan camera");
        helpTooltip.addLine("• Shift + Left Mouse: Alternative pan camera");
        helpTooltip.addLine("• Mouse Wheel: Zoom in/out");
        helpTooltip.addLine("• Left Click: Select entities/buildings");
        helpTooltip.addLine("• Right Click: Move selected villager");
        helpTooltip.addLine("• Double-Click Villager: Drag villager");
        helpTooltip.addLine("• WASD: Alternative pan camera");
        helpTooltip.addLine("• H: Toggle this help display");
        helpTooltip.addLine("• R: Reset camera view");
        
        // Use a different style for the navigation help
        helpTooltip.setColors(
            new Vector4f(0.0f, 0.1f, 0.2f, 0.8f), // Dark blue background
            new Vector4f(0.9f, 0.9f, 1.0f, 1.0f)  // Light blue-white text
        );
        
        return helpTooltip;
    }
    
    /**
     * Sets the current tooltip.
     *
     * @param tooltip the tooltip to display
     */
    public void setCurrentTooltip(Tooltip tooltip) {
        this.currentTooltip = tooltip;
    }
    
    /**
     * Sets the drag tooltip shown during drag operations.
     *
     * @param tooltip the drag tooltip to display
     */
    public void setDragTooltip(Tooltip tooltip) {
        this.dragTooltip = tooltip;
    }
    
    // Selection methods
    
    /**
     * Resets all selection states.
     */
    public void resetSelection() {
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
    }
    
    /**
     * Selects a villager.
     *
     * @param villager the villager to select
     */
    public void selectVillager(Villager villager) {
        selectedVillager = villager;
        selectedBuilding = null;
        selectedVillage = null;
    }
    
    /**
     * Selects a building.
     *
     * @param building the building to select
     */
    public void selectBuilding(Building building) {
        selectedBuilding = building;
        selectedVillager = null;
        selectedVillage = null;
    }
    
    /**
     * Selects a village.
     *
     * @param village the village to select
     */
    public void selectVillage(Village village) {
        selectedVillage = village;
        selectedVillager = null;
        selectedBuilding = null;
    }
    
    /**
     * Cycles through farm task modes.
     */
    public void cycleFarmTaskMode() {
        switch (currentFarmTaskMode) {
            case AUTO:
                currentFarmTaskMode = FarmTaskMode.PLANT_ONLY;
                break;
            case PLANT_ONLY:
                currentFarmTaskMode = FarmTaskMode.HARVEST_ONLY;
                break;
            case HARVEST_ONLY:
                currentFarmTaskMode = FarmTaskMode.AUTO;
                break;
        }
    }
    
    /**
     * Assigns farmers to work at a farm.
     *
     * @param farm the farm to assign farmers to
     */
    public void assignFarmersToFarm(Farm farm) {
        for (Villager villager : gameWorld.getVillagers()) {
            if ("Farmer".equals(villager.getRole())) {
                // Move to a random position within the farm
                float farmCenterX = farm.getX() + farm.getWidth() / 2;
                float farmCenterY = farm.getY() + farm.getHeight() / 2;
                float offsetX = (float)(Math.random() - 0.5) * farm.getWidth() * 0.6f;
                float offsetY = (float)(Math.random() - 0.5) * farm.getHeight() * 0.6f;
                
                villager.moveTo(farmCenterX + offsetX, farmCenterY + offsetY);
                
                // Interrupt current task if not already at this farm
                if (!villager.isAtBuilding(farm)) {
                    villager.interruptTask();
                }
            }
        }
    }
    
    /**
     * Sends workers to a building.
     *
     * @param building the building to send workers to
     */
    public void sendWorkersToBuilding(Building building) {
        for (Villager villager : gameWorld.getVillagers()) {
            // Move worker to building
            float buildingCenterX = building.getX() + building.getWidth() / 2;
            float buildingCenterY = building.getY() + building.getHeight() / 2;
            
            villager.moveTo(buildingCenterX, buildingCenterY);
            
            // Interrupt current task
            villager.interruptTask();
        }
    }
    
    // Getters
    
    public Building getSelectedBuilding() {
        return selectedBuilding;
    }
    
    public Villager getSelectedVillager() {
        return selectedVillager;
    }
    
    public Village getSelectedVillage() {
        return selectedVillage;
    }
    
    public boolean hasSelectedFarm() {
        return selectedBuilding instanceof Farm;
    }
    
    public FarmTaskMode getCurrentFarmTaskMode() {
        return currentFarmTaskMode;
    }
    
    public UIRenderer getUIRenderer() {
        return uiRenderer;
    }
    
    public void cleanup() {
        if (uiRenderer != null) {
            uiRenderer.cleanup();
        }
    }
}