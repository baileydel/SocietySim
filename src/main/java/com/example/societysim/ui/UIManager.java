package com.example.societysim.ui;

import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.objects.Wall;
import com.example.societysim.rendering.RenderUtils;
import com.example.societysim.ui.components.Button;
import com.example.societysim.world.GameWorld;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.entity.Villager;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages all UI-related functionality, including selection state,
 * tooltips, and UI rendering. This centralizes UI logic to follow DRY principles.
 * Updated to include tree and stone selections.
 */
public class UIManager {
    // Rendering
    private final UIRenderer uiRenderer;
    private final Camera camera;
    private final GameWorld gameWorld;

    // Window dimensions
    public static int windowWidth;
    public static int windowHeight;

    // Selection state
    private Village selectedVillage = null;
    private Villager selectedVillager = null;
    private Building selectedBuilding = null;
    private Tree selectedTree = null;       // Added for tree selection
    private Stone selectedStone = null;     // Added for stone selection
    private Wall selectedWall = null;       // Added for wall selection

    // Current tooltip
    private Tooltip currentTooltip = null;
    private Tooltip dragTooltip = null;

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
     * @param gameWorld the game world for entity references
     */
    public UIManager(int windowWidth, int windowHeight, Camera camera, GameWorld gameWorld) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        this.camera = camera;
        this.gameWorld = gameWorld;

        // Create UI renderer
        this.uiRenderer = new UIRenderer(windowWidth, windowHeight);

        // Initialize UI elements
        initializeUI();
    }

    /**
     * Initialize UI elements like buttons.
     */
    private void initializeUI() {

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

        // Update button positions if needed
        // For this example, we'll just keep the test button in the same relative position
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

        // If a villager is selected, render its info panel
        if (selectedVillager != null) {
            // Convert villager's world coordinates to screen coordinates
            float screenX = camera.worldToScreenX(selectedVillager.getX());
            float screenY = camera.worldToScreenY(selectedVillager.getY());

            uiRenderer.renderTooltip(
                    selectedVillager.createTooltip(screenX, screenY)
            );
        }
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
        selectedTree = null;     // Add tree reset
        selectedStone = null;    // Add stone reset
        selectedWall = null;     // Add wall reset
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
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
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
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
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
        selectedTree = null;
        selectedStone = null;
        selectedWall = null;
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
        selectedStone = null;
        selectedWall = null;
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
        selectedTree = null;
        selectedWall = null;
    }

    public void selectWall(Wall wall) {
        selectedWall = wall;
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
        selectedTree = null;
        selectedStone = null;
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