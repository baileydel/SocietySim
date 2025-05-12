package com.example.societysim.engine.input;

import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.tasks.HarvestTreeTask;
import com.example.societysim.tasks.MineStoneTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.world.GameWorld;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.GameEngine;
import com.example.societysim.entity.Villager;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.ui.UIManager;

import java.util.List;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles mouse input for the game with improved navigation controls.
 * Updated to support tooltip-only UI.
 */
public class MouseHandler {
    private Camera camera;
    private GameEngine gameEngine;
    private GameWorld gameWorld;
    private UIManager uiManager;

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
    private boolean usePrimaryButtonForDrag = true; // Changed to true to enable drag by default
    private static final float ZOOM_SENSITIVITY = 0.5f;
    private static final float DOUBLE_CLICK_TIME = 0.3f; // seconds
    private long lastClickTime = 0;

    // Click tracking for distinguishing between drag and click
    private double clickStartX = 0;
    private double clickStartY = 0;
    private static final double DRAG_THRESHOLD = 5.0; // Pixels of movement to consider it a drag
    private boolean potentialDrag = false; // Flag to track potential drag operations

    /**
     * Creates a new mouse handler.
     *
     * @param camera     the camera to control
     * @param gameEngine the game engine for callbacks
     * @param gameWorld  the game world for entity access
     */
    public MouseHandler(Camera camera, GameEngine gameEngine, GameWorld gameWorld) {
        this.camera = camera;
        this.gameEngine = gameEngine;
        this.gameWorld = gameWorld;
        this.uiManager = gameEngine.getUIManager();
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

        // If mouse button is pressed and we might start dragging
        if (leftMousePressed && potentialDrag && !cameraDragging && !isDraggingEntity) {
            // Calculate total movement from click start
            double totalMovement = Math.sqrt(Math.pow(mouseX - clickStartX, 2) + Math.pow(mouseY - clickStartY, 2));

            // If we've moved enough to consider it a drag
            if (totalMovement > DRAG_THRESHOLD) {
                startCameraDrag();
                potentialDrag = false; // No longer a potential drag - it's an actual drag
            }
        }

        // Handle camera dragging - use camera.drag() function
        if (cameraDragging) {
            camera.drag((float) mouseX, (float) mouseY);
        }
        // Handle entity dragging when implemented
        else if (isDraggingEntity && draggedVillager != null) {
            // Convert screen to world coordinates
            float worldX = camera.screenToWorldX((float) mouseX);
            float worldY = camera.screenToWorldY((float) mouseY);

            // Set the villager's target to follow the mouse
            draggedVillager.moveTo(worldX, worldY);
        }
        // Update tooltips when not dragging
        else {
            updateTooltip();
            uiManager.setDragTooltip(null);
        }
    }

    /**
     * Handles mouse button events with improved features for navigation.
     *
     * @param button the mouse button
     * @param action the button action (press or release)
     * @param mods   the modifier keys
     */
    public void handleMouseButton(int button, int action, int mods) {
        // Check for UI interactions first
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            // Handle button press or release through UIManager
            if (action == GLFW_PRESS) {
                // Check if a UI element was clicked
                if (uiManager.handleMousePress(mouseX, mouseY)) {
                    return; // UI element was pressed, don't process further
                }

                leftMousePressed = true;

                // Save the start position and mark as potential drag
                clickStartX = mouseX;
                clickStartY = mouseY;
                potentialDrag = true;

                // Check for double-click
                long currentTime = System.currentTimeMillis();
                boolean isDoubleClick = (currentTime - lastClickTime) / 1000.0f < DOUBLE_CLICK_TIME;
                lastClickTime = currentTime;

                // Handle double-click for entity dragging
                if (isDoubleClick) {
                    // Check for entity to drag
                    Villager villager = checkVillagerSelection(
                            camera.screenToWorldX((float) mouseX),
                            camera.screenToWorldY((float) mouseY));

                    if (villager != null) {
                        // Start entity dragging on double-click
                        startEntityDrag(villager);
                        potentialDrag = false; // Not a potential camera drag anymore
                    }
                }
            } else if (action == GLFW_RELEASE) {
                // Handle button release through UIManager
                if (uiManager.handleMouseRelease(mouseX, mouseY)) {
                    leftMousePressed = false;
                    potentialDrag = false;
                    stopDragging();
                    return; // UI element was clicked, don't process further
                }

                leftMousePressed = false;

                // If this was a potential drag that never started actual dragging,
                // it's a click - handle selection
                if (potentialDrag && !cameraDragging) {
                    handleLeftClick();
                }

                // Reset drag state
                potentialDrag = false;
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
        float zoomAmount = (float) yoffset * ZOOM_SENSITIVITY;

        // Control camera zoom with scroll wheel
        camera.zoom((float) mouseX, (float) mouseY, zoomAmount);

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
        camera.startDrag((float) mouseX, (float) mouseY);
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
        uiManager.selectVillager(villager);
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

        uiManager.setDragTooltip(null);
    }

    /**
     * Handles left mouse button clicks.
     */
    private void handleLeftClick() {
        if (cameraDragging || isDraggingEntity) return;

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        // Reset selection state
        uiManager.resetSelection();

        // Check for villager selection
        Villager selectedVillager = checkVillagerSelection(worldX, worldY);
        if (selectedVillager != null) {
            uiManager.selectVillager(selectedVillager);
            return;
        }

        // Check for tree selection
        Tree selectedTree = checkTreeSelection(worldX, worldY);
        if (selectedTree != null) {
            uiManager.selectTree(selectedTree);
            return;
        }

        // Check for stone selection
        Stone selectedStone = checkStoneSelection(worldX, worldY);
        if (selectedStone != null) {
            uiManager.selectStone(selectedStone);
            return;
        }

        // Check for building selection
        Building selectedBuilding = checkBuildingSelection(worldX, worldY);
        if (selectedBuilding != null) {
            uiManager.selectBuilding(selectedBuilding);

            // If the building is a farm, assign farmers to work there
            if (selectedBuilding instanceof Farm) {
                // Farm-specific logic...
            } else {
                // Other building logic...
            }
            return;
        }

        // Check for village selection
        Village selectedVillage = checkVillageSelection(worldX, worldY);
        if (selectedVillage != null) {
            uiManager.selectVillage(selectedVillage);
            return;
        }
    }

    /**
     * Handles right mouse button clicks.
     */
    private void handleRightClick() {
        if (cameraDragging) return;

        // Convert to world coordinates
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        // Get the current selection
        Villager selectedVillager = uiManager.getSelectedVillager();

        // If we have a selected villager, move them to the clicked location
        if (selectedVillager != null) {
            selectedVillager.moveTo(worldX, worldY);
            return;
        }

        // Right-click on a selected farm toggles farm task mode
        Building selectedBuilding = uiManager.getSelectedBuilding();
        if (selectedBuilding instanceof Farm) {
            // Farm-specific logic...
        }

        // Right-click on a selected tree could initiate a harvest task
        Tree selectedTree = uiManager.getSelectedTree();
        if (selectedTree != null && selectedTree.isHarvestable()) {
            // Find closest villager to assign harvest task
            Villager closestVillager = findClosestVillager(selectedTree.getX(), selectedTree.getY());
            if (closestVillager != null) {
                try {
                    Task harvestTask = new HarvestTreeTask(closestVillager, selectedTree);
                    closestVillager.assignTask(harvestTask, 75); // High priority
                    System.out.println("Assigned tree harvesting task to " + closestVillager);
                } catch (Exception e) {
                    System.err.println("Could not assign harvest task: " + e.getMessage());
                }
            }
            return;
        }

        // Right-click on a selected stone could initiate a mining task
        Stone selectedStone = uiManager.getSelectedStone();
        if (selectedStone != null && selectedStone.isHarvestable()) {
            // Find closest villager to assign mining task
            Villager closestVillager = findClosestVillager(selectedStone.getX(), selectedStone.getY());
            if (closestVillager != null) {
                try {
                    Task miningTask = new MineStoneTask(closestVillager, selectedStone);
                    closestVillager.assignTask(miningTask, 75); // High priority
                    System.out.println("Assigned stone mining task to " + closestVillager);
                } catch (Exception e) {
                    System.err.println("Could not assign mining task: " + e.getMessage());
                }
            }
            return;
        }
    }

    /**
     * Finds the closest villager to a position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the closest villager, or null if none are found
     */
    private Villager findClosestVillager(float x, float y) {
        List<Villager> villagers = gameWorld.getVillagers();
        Villager closest = null;
        float closestDistance = Float.MAX_VALUE;

        for (Villager villager : villagers) {
            float dx = villager.getX() - x;
            float dy = villager.getY() - y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance < closestDistance) {
                closest = villager;
                closestDistance = distance;
            }
        }

        return closest;
    }

    /**
     * Checks for tree selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected tree, or null if none
     */
    private Tree checkTreeSelection(float worldX, float worldY) {
        return gameWorld.findTreeAt(worldX, worldY);
    }

    /**
     * Checks for stone selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected stone, or null if none
     */
    private Stone checkStoneSelection(float worldX, float worldY) {
        return gameWorld.findStoneAt(worldX, worldY);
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
            if (worldX >= village.getX() && worldX <= village.getX() + village.getSizeF() &&
                    worldY >= village.getY() && worldY <= village.getY() + village.getSizeF()) {
                return village;
            }
        }

        return null;
    }

    /**
     * Updates the current tooltip based on mouse position.
     */
    /**
     * Updates the current tooltip based on mouse position.
     * Updated to handle tree and stone tooltips.
     */
    private void updateTooltip() {
        // Do not update tooltip while dragging
        if (cameraDragging || isDraggingEntity) {
            return;
        }

        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        // Reset tooltip
        Tooltip currentTooltip = null;

        // Check for tooltips on villagers (highest priority)
        List<Villager> villagers = gameWorld.getVillagers();
        for (Villager villager : villagers) {
            if (villager.isInside(worldX, worldY)) {
                currentTooltip = villager.createTooltip(mouseX, mouseY);
                break;
            }
        }

        // Check for tooltips on trees if no villager tooltip
        if (currentTooltip == null) {
            Tree tree = gameWorld.findTreeAt(worldX, worldY);
            if (tree != null) {
                currentTooltip = tree.createTooltip((float) mouseX, (float) mouseY);
            }
        }

        // Check for tooltips on stones if no tree or villager tooltip
        if (currentTooltip == null) {
            Stone stone = gameWorld.findStoneAt(worldX, worldY);
            if (stone != null) {
                currentTooltip = stone.createTooltip((float) mouseX, (float) mouseY);
            }
        }

        // Check for tooltips on buildings if no other tooltip
        if (currentTooltip == null) {
            List<Village> villages = gameWorld.getVillages();
            for (Village village : villages) {
                for (Building building : village.getBuildings()) {
                    if (building.isInside(worldX, worldY)) {
                        currentTooltip = building.createTooltip((float) mouseX, (float) mouseY);
                        break;
                    }
                }
                if (currentTooltip != null) break;
            }
        }

        // Check for tooltips on villages if no other tooltip
        if (currentTooltip == null) {
            List<Village> villages = gameWorld.getVillages();
            for (Village village : villages) {
                if (worldX >= village.getX() && worldX <= village.getX() + village.getSizeF() &&
                        worldY >= village.getY() && worldY <= village.getY() + village.getSizeF()) {
                    currentTooltip = village.createTooltip((float) mouseX, (float) mouseY);
                    break;
                }
            }
        }

        // Update UI manager with new tooltip
        uiManager.setCurrentTooltip(currentTooltip);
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
