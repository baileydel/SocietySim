package com.example.societysim.rendering;

import com.example.societysim.GameWorld;
import com.example.societysim.Tooltip;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.GameEngine;
import com.example.societysim.entity.Villager;


import java.util.List;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles mouse input for the game.
 */
public class MouseHandler {
    private Camera camera;
    private GameEngine gameEngine;
    private GameWorld gameWorld;

    // Mouse position
    private double mouseX = 0;
    private double mouseY = 0;

    // Mouse button states
    private boolean leftMousePressed = false;
    private boolean rightMousePressed = false;
    private boolean middleMousePressed = false;

    // Dragging state
    private boolean dragging = false;

    // Tooltip
    private Tooltip currentTooltip = null;

    /**
     * Creates a new mouse handler.
     *
     * @param camera the camera to control
     * @param gameEngine the game engine for callbacks
     * @param gameWorld the game world for entity access
     */
    public MouseHandler(Camera camera, GameEngine gameEngine, GameWorld gameWorld) {
        this.camera = camera;
        this.gameEngine = gameEngine;
        this.gameWorld = gameWorld;
    }

    /**
     * Handles mouse movement events.
     *
     * @param xpos the mouse x-coordinate
     * @param ypos the mouse y-coordinate
     */
    public void handleMouseMove(double xpos, double ypos) {
        // Update mouse position
        mouseX = xpos;
        mouseY = ypos;

        // Handle camera dragging
        if (dragging) {
            camera.drag((float)xpos, (float)ypos);
        }

        // Update tooltips
        updateTooltip();
    }

    /**
     * Handles mouse button events.
     *
     * @param button the mouse button
     * @param action the button action (press or release)
     * @param mods the modifier keys
     */
    public void handleMouseButton(int button, int action, int mods) {
        // Update button states
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            leftMousePressed = (action == GLFW_PRESS);

            if (leftMousePressed) {
                handleLeftClick();
            }
        } else if (button == GLFW_MOUSE_BUTTON_RIGHT) {
            rightMousePressed = (action == GLFW_PRESS);

            if (rightMousePressed) {
                handleRightClick();
            }
        } else if (button == GLFW_MOUSE_BUTTON_MIDDLE) {
            middleMousePressed = (action == GLFW_PRESS);

            // Middle button controls camera dragging
            if (middleMousePressed) {
                startDragging();
            } else {
                stopDragging();
            }
        }
    }

    /**
     * Handles mouse scroll events.
     *
     * @param xoffset horizontal scroll amount (unused)
     * @param yoffset vertical scroll amount
     */
    public void handleScroll(double xoffset, double yoffset) {
        // Control camera zoom with scroll wheel
        camera.zoom((float)mouseX, (float)mouseY, (float)yoffset);
    }

    /**
     * Starts camera dragging.
     */
    private void startDragging() {
        dragging = true;
        camera.startDrag((float)mouseX, (float)mouseY);
    }

    /**
     * Stops camera dragging.
     */
    private void stopDragging() {
        dragging = false;
        camera.endDrag();
    }

    /**
     * Handles left mouse button clicks.
     */
    private void handleLeftClick() {
        if (dragging) return;

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float)mouseX);
        float worldY = camera.screenToWorldY((float)mouseY);

        // Reset selection state
        gameEngine.resetSelection();

        // Check for villager selection
        Villager selectedVillager = checkVillagerSelection(worldX, worldY);
        if (selectedVillager != null) {
            gameEngine.selectVillager(selectedVillager);
            return;
        }

        // Check for building selection
        Building selectedBuilding = checkBuildingSelection(worldX, worldY);
        if (selectedBuilding != null) {
            gameEngine.selectBuilding(selectedBuilding);

            // If the building is a farm, assign farmers to work there
            if (selectedBuilding instanceof Farm) {
                gameEngine.assignFarmersToFarm((Farm)selectedBuilding);
            } else {
                // For other buildings, send workers there
                gameEngine.sendWorkersToBuilding(selectedBuilding);
            }
            return;
        }

        // Check for village selection
        Village selectedVillage = checkVillageSelection(worldX, worldY);
        if (selectedVillage != null) {
            gameEngine.selectVillage(selectedVillage);
            return;
        }
    }

    /**
     * Handles right mouse button clicks.
     */
    private void handleRightClick() {
        if (dragging) return;

        // Right-click on a selected farm toggles farm task mode
        Building selectedBuilding = gameEngine.getSelectedBuilding();
        if (selectedBuilding instanceof Farm) {
            gameEngine.cycleFarmTaskMode();
        }
    }

    /**
     * Checks for villager selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected villager, or null if none
     */
    private Villager checkVillagerSelection(float worldX, float worldY) {
        List<Villager> villagers = gameWorld.getVillagers();
        for (Villager villager : villagers) {
            if (villager.isInside(worldX, worldY)) {
                return villager;
            }
        }
        return null;
    }

    /**
     * Checks for building selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected building, or null if none
     */
    private Building checkBuildingSelection(float worldX, float worldY) {
        List<Village> villages = gameWorld.getVillages();

        for (Village village : villages) {
            for (Building building : village.getBuildings()) {
                if (building.isInside(worldX, worldY)) {
                    return building;
                }
            }
        }

        return null;
    }

    /**
     * Checks for village selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected village, or null if none
     */
    private Village checkVillageSelection(float worldX, float worldY) {
        List<Village> villages = gameWorld.getVillages();

        for (Village village : villages) {
            if (worldX >= village.getX() && worldX <= village.getX() + village.getSize() &&
                    worldY >= village.getY() && worldY <= village.getY() + village.getSize()) {
                return village;
            }
        }

        return null;
    }

    /**
     * Updates the current tooltip based on mouse position.
     */
    private void updateTooltip() {
        // Reset tooltip
        currentTooltip = null;

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float)mouseX);
        float worldY = camera.screenToWorldY((float)mouseY);

        // Check for tooltips on villagers (highest priority)
        List<Villager> villagers = gameWorld.getVillagers();
        for (Villager villager : villagers) {
            if (villager.isInside(worldX, worldY)) {
                currentTooltip = villager.createTooltip((float)mouseX, (float)mouseY);
                return;
            }
        }

        // Check for tooltips on buildings
        List<Village> villages = gameWorld.getVillages();
        for (Village village : villages) {
            for (Building building : village.getBuildings()) {
                if (building.isInside(worldX, worldY)) {
                    currentTooltip = building.createTooltip((float)mouseX, (float)mouseY);
                    return;
                }
            }
        }

        // Check for tooltips on villages (lowest priority)
        for (Village village : villages) {
            if (worldX >= village.getX() && worldX <= village.getX() + village.getSize() &&
                    worldY >= village.getY() && worldY <= village.getY() + village.getSize()) {
                currentTooltip = village.createTooltip((float)mouseX, (float)mouseY);
                return;
            }
        }
    }

    /**
     * Gets the current tooltip to display.
     *
     * @return the current tooltip, or null if none
     */
    public Tooltip getTooltip() {
        return currentTooltip;
    }

    /**
     * Gets the current mouse x-coordinate.
     *
     * @return the mouse x-coordinate
     */
    public double getMouseX() {
        return mouseX;
    }

    /**
     * Gets the current mouse y-coordinate.
     *
     * @return the mouse y-coordinate
     */
    public double getMouseY() {
        return mouseY;
    }
}