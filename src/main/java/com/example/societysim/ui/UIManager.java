package com.example.societysim.ui;


import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.FarmPlot;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.entity.Villager;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.objects.Wall;
import com.example.societysim.ui.components.Button;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages all UI-related functionality, including selection state,
 * tooltips, and UI rendering. This centralizes UI logic to follow DRY principles.
 * Updated to include tree and stone selections.
 */
public class UIManager {
    // Rendering
    private UIRenderer uiRenderer;
    private final Camera camera;
    private final SimulationEngine engine;

    // Window dimensions
    public static int windowWidth;
    public static int windowHeight;

    // Selection state
    private Village selectedVillage = null;
    private Villager selectedVillager = null;
    private Building selectedBuilding = null;
    private Farm selectedFarm = null;       // Added for farm selection
    private FarmPlot selectedFarmPlot = null; // Added for farm plot selection
    private Tree selectedTree = null;       // Added for tree selection
    private Stone selectedStone = null;     // Added for stone selection
    private Wall selectedWall = null;       // Added for wall selection

    // Current tooltip
    private Tooltip currentTooltip = null;
    private Tooltip dragTooltip = null;

    // Camera following
    private boolean followingVillager = false;

    // UI Buttons
    private final List<Button> buttons = new ArrayList<>();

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
     * @param engine the simulation engine for time controls
     */
    public UIManager(int windowWidth, int windowHeight, Camera camera, SimulationEngine engine) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        this.camera = camera;
        this.engine = engine;

        // Create UI renderer (WorldRenderer will be set later)
        this.uiRenderer = new UIRenderer(windowWidth, windowHeight);

        // Initialize UI elements
        initializeUI();
        
        // Initialize time controls
        initializeTimeControls();
    }

    /**
     * Initialize UI elements like buttons.
     */
    private void initializeUI() {

    }
    
    // Time control UI elements
    private Button pauseButton;
    private Button playButton;
    private Button speedButton;
    
    /**
     * Initializes time control buttons.
     */
    private void initializeTimeControls() {
        // Create pause button
        pauseButton = new Button(
                0, 0, 40, 40,
                "⏸️",
                this::togglePause
        );
        pauseButton.setTextSize(1.2f);
        pauseButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));

        // Create play button (initially hidden)
        playButton = new Button(
                0, 0, 40, 40,
                "▶️",
                this::togglePause
        );
        playButton.setTextSize(1.2f);
        playButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));

        // Create speed button with initial speed
        speedButton = new Button(
                0, 0, 40, 40,
                engine.getSpeedLabel(),
                this::cycleSpeed
        );
        speedButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        
        // Position buttons
        positionTimeControlButtons();
        
        // Add buttons to UI manager
        addButton(pauseButton);
        addButton(playButton);
        addButton(speedButton);

        // Initially hide the play button (since game starts in play mode)
        playButton.setVisible(false);
    }
    
    /**
     * Positions the time control buttons at the top center.
     */
    private void positionTimeControlButtons() {
        // Position at the top center
        float buttonY = 10; // 10 pixels from the top
        float buttonSpacing = 10; // 10 pixels between buttons
        float centerX = windowWidth / 2.0f;

        pauseButton.setX(centerX - pauseButton.getWidth() - buttonSpacing / 2);
        pauseButton.setY(buttonY);

        playButton.setX(centerX - playButton.getWidth() - buttonSpacing / 2);
        playButton.setY(buttonY);

        speedButton.setX(centerX + buttonSpacing / 2);
        speedButton.setY(buttonY);
    }
    
    /**
     * Toggles pause state via the engine.
     */
    private void togglePause() {
        boolean paused = engine.togglePause();
        updateTimeControlVisibility(paused);
        System.out.println("Game " + (paused ? "paused" : "resumed"));
    }
    
    /**
     * Cycles speed via the engine.
     */
    private void cycleSpeed() {
        String speedLabel = engine.cycleSpeed();
        updateSpeedDisplay(speedLabel);
        System.out.println("Game speed set to " + speedLabel);
    }
    
    /**
     * Updates time control button visibility based on pause state.
     * @param isPaused true if game is paused
     */
    public void updateTimeControlVisibility(boolean isPaused) {
        pauseButton.setVisible(!isPaused);
        playButton.setVisible(isPaused);
    }
    
    /**
     * Updates the speed button display.
     * @param speedLabel the new speed label (e.g., "2x")
     */
    public void updateSpeedDisplay(String speedLabel) {
        speedButton.setText(speedLabel);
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

        // Update time control button positions
        positionTimeControlButtons();
        if (!buttons.isEmpty()) {
            Button testButton = buttons.get(0);
            testButton.setX(width - 150);
        }
    }

    /**
     * Updates the UI state, checking timers, button hover states, and other time-based UI elements.
     */
    public void update() {
        // Update button states
        double mouseX = camera.getLastMouseX();
        double mouseY = camera.getLastMouseY();

        for (Button button : buttons) {
            button.update(mouseX, mouseY);
        }

        // Update camera following
        if (followingVillager && selectedVillager != null) {
            // Center camera on selected villager
            float villagerWorldX = selectedVillager.getX();
            float villagerWorldY = selectedVillager.getY();
            
            // Calculate the offset needed to center the villager on screen
            float targetOffsetX = (windowWidth / 2.0f) / camera.getScale() - villagerWorldX;
            float targetOffsetY = (windowHeight / 2.0f) / camera.getScale() - villagerWorldY;
            
            camera.setOffsetX(targetOffsetX);
            camera.setOffsetY(targetOffsetY);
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

        // Render UI elements (tooltips and info panels)
        uiRenderer.render(
                calendar,
                fps,
                tps,
                selectedVillager,
                selectedBuilding,
                selectedVillage,
                selectedTree,         // Add selected tree
                selectedStone,        // Add selected stone
                tooltip,
                buttons
        );

        // Tooltips are now only shown on hover via MouseHandler, not on selection
    }

    /**
     * Handles mouse press events for UI elements.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return true if a UI element was clicked
     */
    public boolean handleMousePress(double mouseX, double mouseY) {
        // Check buttons
        for (Button button : buttons) {
            if (button.onMousePressed(mouseX, mouseY)) {
                return true; // Button was pressed
            }
        }

        return false; // No UI element was pressed
    }

    /**
     * Handles mouse release events for UI elements.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return true if a UI element was clicked
     */
    public boolean handleMouseRelease(double mouseX, double mouseY) {
        // Check buttons
        for (Button button : buttons) {
            if (button.onMouseReleased(mouseX, mouseY)) {
                return true; // Button was clicked
            }
        }

        return false; // No UI element was clicked
    }

    /**
     * Adds a button to the UI.
     *
     * @param button the button to add
     */
    public void addButton(Button button) {
        buttons.add(button);
    }

    /**
     * Removes a button from the UI.
     *
     * @param button the button to remove
     * @return true if the button was removed
     */
    public boolean removeButton(Button button) {
        return buttons.remove(button);
    }

    /**
     * Gets all buttons in the UI.
     *
     * @return a list of UI buttons
     */
    public List<Button> getButtons() {
        return new ArrayList<>(buttons);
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
        selectedFarm = null;     // Add farm reset
        selectedFarmPlot = null; // Add farm plot reset
        selectedTree = null;     // Add tree reset
        selectedStone = null;    // Add stone reset
        selectedWall = null;     // Add wall reset
        
        // Stop following when selection is reset
        followingVillager = false;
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
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
        
        // Automatically start following the selected villager
        followingVillager = true;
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
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
    }

    /**
     * Selects a farm.
     *
     * @param farm the farm to select
     */
    public void selectFarm(Farm farm) {
        selectedFarm = farm;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
    }

    /**
     * Selects a farm plot.
     *
     * @param farmPlot the farm plot to select
     */
    public void selectFarmPlot(FarmPlot farmPlot) {
        selectedFarmPlot = farmPlot;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedFarm = null;
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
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
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
    }

    /**
     * Selects a tree.
     *
     * @param tree the tree to select
     */
    public void selectTree(Tree tree) {
        selectedTree = tree;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedStone = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
    }

    /**
     * Selects a stone.
     *
     * @param stone the stone to select
     */
    public void selectStone(Stone stone) {
        selectedStone = stone;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedWall = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
    }

    public void selectWall(Wall wall) {
        selectedWall = wall;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedFarm = null;
        selectedFarmPlot = null;
        selectedTree = null;
        selectedStone = null;
        
        // Stop following when selecting other objects
        followingVillager = false;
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

    public Tree getSelectedTree() {
        return selectedTree;
    }

    public Stone getSelectedStone() {
        return selectedStone;
    }

    public Wall getSelectedWall() {
        return selectedWall;
    }

    public Farm getSelectedFarm() {
        return selectedFarm;
    }

    public FarmPlot getSelectedFarmPlot() {
        return selectedFarmPlot;
    }

    public FarmTaskMode getCurrentFarmTaskMode() {
        return currentFarmTaskMode;
    }

    public UIRenderer getUIRenderer() {
        return uiRenderer;
    }

    /**
     * Gets whether the camera is currently following a villager.
     *
     * @return true if camera is following a villager
     */
    public boolean isFollowingVillager() {
        return followingVillager;
    }

    /**
     * Sets whether the camera should follow the selected villager.
     *
     * @param following true to enable following, false to disable
     */
    public void setFollowingVillager(boolean following) {
        this.followingVillager = following;
    }

    /**
     * Toggles camera following for the selected villager.
     */
    public void toggleVillagerFollowing() {
        if (selectedVillager != null) {
            followingVillager = !followingVillager;
        }
    }

    /**
     * Stops camera following. Called when user initiates camera drag.
     */
    public void stopFollowing() {
        followingVillager = false;
    }

    /**
     * Sets the world renderer for the UI system.
     * This enables textured rendering for inventory grids.
     * 
     * @param worldRenderer the world renderer
     */
    public void setWorldRenderer(com.example.societysim.rendering.WorldRenderer worldRenderer) {
        if (uiRenderer != null) {
            // Create a new UIRenderer with the world renderer
            uiRenderer.cleanup();
            uiRenderer = new UIRenderer(windowWidth, windowHeight, worldRenderer);
        }
    }

    public void cleanup() {
        if (uiRenderer != null) {
            uiRenderer.cleanup();
        }


    }
}