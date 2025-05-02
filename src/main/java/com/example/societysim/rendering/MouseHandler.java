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
 * Handles mouse input for the game with improved navigation controls.
 */
public class MouseHandler {
    private Camera camera;
    private GameEngine gameEngine;
    private GameWorld gameWorld;

    // Mouse position
    private double mouseX = 0;
    private double mouseY = 0;
    private double lastMouseX = 0;
    private double lastMouseY = 0;

    // Mouse button states
    private boolean leftMousePressed = false;
    private boolean rightMousePressed = false;
    private boolean middleMousePressed = false;

    // Dragging modes
    private boolean cameraDragging = false;
    private boolean selectionDragging = false;

    // Selection states
    private boolean isDraggingEntity = false;
    private Villager draggedVillager = null;

    // Mouse behavior preferences
    private boolean usePrimaryButtonForDrag = false; // When true, left button drags camera
    private static final float ZOOM_SENSITIVITY = 0.5f;
    private static final float DOUBLE_CLICK_TIME = 0.3f; // seconds
    private long lastClickTime = 0;

    // Tooltip
    private Tooltip currentTooltip = null;
    private Tooltip dragTooltip = null;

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
        // Store previous position
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        // Update mouse position
        mouseX = xpos;
        mouseY = ypos;

        // Calculate movement delta
        double dx = mouseX - lastMouseX;
        double dy = mouseY - lastMouseY;

        // Handle camera dragging - use camera.drag() function
        if (cameraDragging) {
            camera.drag((float)mouseX, (float)mouseY);

            // Optionally show a dragging tooltip
            if (dragTooltip == null) {
                dragTooltip = new Tooltip((float)mouseX + 15, (float)mouseY + 15);
                dragTooltip.addLine("Dragging Map");
            } else {
                dragTooltip.setPosition((float)mouseX + 15, (float)mouseY + 15);
            }
        }
        // Handle entity dragging when implemented
        else if (isDraggingEntity && draggedVillager != null) {
            // Convert screen to world coordinates
            float worldX = camera.screenToWorldX((float)mouseX);
            float worldY = camera.screenToWorldY((float)mouseY);

            // Set the villager's target to follow the mouse
            draggedVillager.moveTo(worldX, worldY);
        }
        // Update tooltips when not dragging
        else {
            updateTooltip();
            dragTooltip = null;
        }
    }

    /**
     * Handles mouse button events with improved features for navigation.
     *
     * @param button the mouse button
     * @param action the button action (press or release)
     * @param mods the modifier keys
     */
    public void handleMouseButton(int button, int action, int mods) {
        // Update button states
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            leftMousePressed = (action == GLFW_PRESS);

            // Handle left click or drag
            if (leftMousePressed) {
                // Check for double-click
                long currentTime = System.currentTimeMillis();
                boolean isDoubleClick = (currentTime - lastClickTime) / 1000.0f < DOUBLE_CLICK_TIME;
                lastClickTime = currentTime;

                // If configured for camera drag with left button or holding shift
                if (usePrimaryButtonForDrag || (mods & GLFW_MOD_SHIFT) != 0) {
                    startCameraDrag();
                } else {
                    // Check for entity to drag first
                    Villager villager = checkVillagerSelection(
                            camera.screenToWorldX((float)mouseX),
                            camera.screenToWorldY((float)mouseY));

                    if (villager != null && isDoubleClick) {
                        // Start entity dragging on double-click
                        startEntityDrag(villager);
                    } else {
                        // Otherwise normal selection
                        handleLeftClick();
                    }
                }
            } else {
                // Left button released
                stopDragging();
            }
        } else if (button == GLFW_MOUSE_BUTTON_RIGHT) {
            rightMousePressed = (action == GLFW_PRESS);

            if (rightMousePressed) {
                if ((mods & GLFW_MOD_SHIFT) != 0) {
                    startCameraDrag(); // Allow right+shift for camera drag too
                } else {
                    handleRightClick();
                }
            } else {
                stopDragging();
            }
        } else if (button == GLFW_MOUSE_BUTTON_MIDDLE) {
            middleMousePressed = (action == GLFW_PRESS);

            // Middle button controls camera dragging
            if (middleMousePressed) {
                startCameraDrag();
            } else {
                stopDragging();
            }
        }
    }

    /**
     * Handles mouse scroll events with enhanced zoom behavior.
     *
     * @param xoffset horizontal scroll amount (unused)
     * @param yoffset vertical scroll amount
     */
    public void handleScroll(double xoffset, double yoffset) {
        // Scale yoffset by sensitivity factor for smoother zooming
        float zoomAmount = (float)yoffset * ZOOM_SENSITIVITY;

        // Control camera zoom with scroll wheel
        camera.zoom((float)mouseX, (float)mouseY, zoomAmount);

        // Update tooltips after zooming
        updateTooltip();
    }

    /**
     * Starts camera dragging.
     */
    private void startCameraDrag() {
        cameraDragging = true;
        selectionDragging = false;
        isDraggingEntity = false;
        camera.startDrag((float)mouseX, (float)mouseY);
    }

    /**
     * Starts dragging an entity.
     *
     * @param villager the villager to drag
     */
    private void startEntityDrag(Villager villager) {
        draggedVillager = villager;
        isDraggingEntity = true;
        cameraDragging = false;
        selectionDragging = false;

        // Select the villager
        gameEngine.selectVillager(villager);
    }

    /**
     * Stops any active dragging.
     */
    private void stopDragging() {
        if (cameraDragging) {
            camera.endDrag();
            cameraDragging = false;
        }

        if (isDraggingEntity) {
            isDraggingEntity = false;
            draggedVillager = null;
        }

        dragTooltip = null;
    }

    /**
     * Handles left mouse button clicks.
     */
    private void handleLeftClick() {
        if (cameraDragging || isDraggingEntity) return;

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float)mouseX);
        float worldY = camera.screenToWorldY((float)mouseY);

        // Debug output
        System.out.println("Click at screen: " + mouseX + "," + mouseY +
                " world: " + worldX + "," + worldY);

        // Reset selection state
        gameEngine.resetSelection();

        // Check for villager selection
        Villager selectedVillager = checkVillagerSelection(worldX, worldY);
        if (selectedVillager != null) {
            System.out.println("Selected villager at " + selectedVillager.getX() + "," + selectedVillager.getY());
            gameEngine.selectVillager(selectedVillager);
            return;
        }

        // Check for building selection
        Building selectedBuilding = checkBuildingSelection(worldX, worldY);
        if (selectedBuilding != null) {
            System.out.println("Selected building at " + selectedBuilding.getX() + "," + selectedBuilding.getY());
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
            System.out.println("Selected village at " + selectedVillage.getX() + "," + selectedVillage.getY());
            gameEngine.selectVillage(selectedVillage);
            return;
        }
    }

    /**
     * Handles right mouse button clicks.
     */
    private void handleRightClick() {
        if (cameraDragging) return;

        // Convert to world coordinates
        float worldX = camera.screenToWorldX((float)mouseX);
        float worldY = camera.screenToWorldY((float)mouseY);

        // Get the current selection
        Villager selectedVillager = gameEngine.getSelectedVillager();

        // If we have a selected villager, move them to the clicked location
        if (selectedVillager != null) {
            selectedVillager.moveTo(worldX, worldY);
            return;
        }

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
        // Do not update tooltip while dragging
        if (cameraDragging || isDraggingEntity) {
            return;
        }

        // Reset tooltip
        currentTooltip = null;

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float)mouseX);
        float worldY = camera.screenToWorldY((float)mouseY);

        // Check for tooltips on villagers (highest priority)
        List<Villager> villagers = gameWorld.getVillagers();
        for (Villager villager : villagers) {
            if (villager.isInside(worldX, worldY)) {
                currentTooltip = villager.createTooltip(mouseX, mouseY);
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
     * Gets the current tooltip to display (either object tooltip or drag tooltip).
     *
     * @return the current tooltip, or null if none
     */
    public Tooltip getTooltip() {
        if (dragTooltip != null) {
            return dragTooltip;
        }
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

    /**
     * Sets whether the primary (left) mouse button should be used for camera dragging.
     *
     * @param usePrimaryForDrag true to use left button for dragging, false to use middle button
     */
    public void setUsePrimaryButtonForDrag(boolean usePrimaryForDrag) {
        this.usePrimaryButtonForDrag = usePrimaryForDrag;
    }

    /**
     * Checks if the camera is currently being dragged.
     *
     * @return true if camera is being dragged
     */
    public boolean isCameraDragging() {
        return cameraDragging;
    }

    /**
     * Checks if an entity is currently being dragged.
     *
     * @return true if an entity is being dragged
     */
    public boolean isEntityDragging() {
        return isDraggingEntity;
    }
}