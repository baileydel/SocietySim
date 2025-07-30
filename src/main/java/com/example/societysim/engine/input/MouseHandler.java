package com.example.societysim.engine.input;

import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.objects.Wall;
import com.example.societysim.tasks.HarvestTreeTask;
import com.example.societysim.tasks.MineStoneTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.world.GameWorld;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.FarmPlot;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.GameEngine;
import com.example.societysim.entity.Villager;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.ui.UIManager;

import java.util.List;

import static org.lwjgl.glfw.GLFW.*;
import org.lwjgl.glfw.GLFW;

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
    
    // Trackpad gesture sensitivity settings
    private float trackpadPanSensitivity = 20.0f;
    private float trackpadZoomSensitivity = 0.8f;
    private double gestureThreshold = 2.0; // Threshold for detecting pinch vs scroll
    
    // Enhanced pinch detection using momentum and timing (more aggressive for true pinch detection)
    private long lastScrollTime = 0;
    private double lastYOffset = 0;
    private double scrollAccumulator = 0;
    private int consecutiveVerticalScrolls = 0;
    private static final long PINCH_DETECTION_WINDOW_MS = 80; // Shorter window for rapid detection
    private static final double PINCH_ACCELERATION_THRESHOLD = 1.5; // Lower threshold, more sensitive
    
    // Alternative: Force all vertical scroll to be treated as pinch zoom (for testing)
    private boolean forceTrackpadZoomMode = false;
    
    // Wall placement mode
    private boolean wallPlacementMode = false;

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
        this.uiManager = gameEngine.getUIManager(); // May be null initially
    }
    
    /**
     * Sets the UI manager after it's been created.
     * 
     * @param uiManager the UI manager to set
     */
    public void setUIManager(UIManager uiManager) {
        this.uiManager = uiManager;
    }

    /**
     * Sets up GLFW mouse callbacks for the specified window.
     * This method should be called during window initialization.
     *
     * @param window the GLFW window handle
     */
    public void setupMouseCallbacks(long window) {
        // Setup cursor position callback
        glfwSetCursorPosCallback(window, (windowHandle, xpos, ypos) -> {
            handleMouseMove(xpos, ypos);
        });

        // Setup mouse button callback
        glfwSetMouseButtonCallback(window, (windowHandle, button, action, mods) -> {
            handleMouseButton(button, action, mods);
        });

        // Setup scroll callback
        glfwSetScrollCallback(window, (windowHandle, xoffset, yoffset) -> {
            handleScroll(xoffset, yoffset);
        });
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
                // it's a click - handle selection or wall placement
                if (potentialDrag && !cameraDragging) {
                    if (wallPlacementMode) {
                        handleWallPlacement();
                    } else {
                        handleLeftClick();
                    }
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
     * Handles mouse scroll events with platform-specific behavior.
     * - Mouse wheel on Windows/Linux: zoom in/out
     * - Trackpad on macOS: pan up/down unless pinch gesture detected
     *
     * @param xoffset horizontal scroll amount (trackpad pan or horizontal scroll wheel)
     * @param yoffset vertical scroll amount (trackpad pan or vertical scroll wheel)
     */
    public void handleScroll(double xoffset, double yoffset) {
        boolean hasHorizontalMovement = Math.abs(xoffset) > 0.01;
        boolean hasVerticalMovement = Math.abs(yoffset) > 0.01;

        // Detect if we're on macOS by checking system property
        String osName = System.getProperty("os.name").toLowerCase();
        boolean isMacOS = osName.contains("mac") || osName.contains("darwin");

        if (forceTrackpadZoomMode) {
            // Force mode: treat all vertical movement as zoom (for testing)
            if (hasVerticalMovement) {
                handleTraditionalZoom(yoffset);
            }
            resetPinchDetection();
        }
        else if (isMacOS) {
            // macOS: Check for pinch gesture, otherwise treat as pan
            if (hasHorizontalMovement || hasVerticalMovement) {
                boolean isPinchGesture = detectPinchGesture(yoffset) && !hasHorizontalMovement;

                if (isPinchGesture) {
                    handleTrackpadZoom(yoffset);
                } else {
                    // Default on macOS: treat as pan (including pure vertical)
                    handleTrackpadPan(xoffset, yoffset);
                    resetPinchDetection();
                }
            } else {
                resetPinchDetection();
            }
        }
        else {
            // Windows/Linux: Mouse wheel should zoom
            if (hasVerticalMovement) {
                handleTraditionalZoom(yoffset);
            }
            // Horizontal scroll can still pan on some mice
            if (hasHorizontalMovement) {
                handleTrackpadPan(xoffset, 0);
            }
            resetPinchDetection();
        }

        // Update tooltips after any scroll/gesture
        updateTooltip();
    }
    
    /**
     * Enhanced pinch gesture detection using multiple criteria:
     * 1. Magnitude threshold
     * 2. Acceleration/momentum analysis
     * 3. Timing patterns
     * 4. Consecutive scroll behavior
     */
    private boolean detectPinchGesture(double yoffset) {
        long currentTime = System.currentTimeMillis();
        double acceleration = Math.abs(yoffset - lastYOffset);
        
        // Criterion 1: Large magnitude (original method)
        boolean largeMagnitude = Math.abs(yoffset) > gestureThreshold;
        
        // Criterion 2: High acceleration (rapid change in scroll speed)
        boolean highAcceleration = acceleration > PINCH_ACCELERATION_THRESHOLD;
        
        // Criterion 3: Rapid consecutive scrolls in same direction
        boolean sameDirection = (yoffset * lastYOffset) > 0; // Same sign
        if (sameDirection && (currentTime - lastScrollTime) < PINCH_DETECTION_WINDOW_MS) {
            consecutiveVerticalScrolls++;
            scrollAccumulator += Math.abs(yoffset);
        } else {
            resetPinchDetection();
            consecutiveVerticalScrolls = 1;
            scrollAccumulator = Math.abs(yoffset);
        }
        
        // Criterion 4: Accumulated scroll magnitude in short time (more aggressive)
        boolean rapidAccumulation = (consecutiveVerticalScrolls >= 2 && scrollAccumulator > 3.0);
        
        // Update state for next call
        lastScrollTime = currentTime;
        lastYOffset = yoffset;
        
        // Debug output
        System.out.printf("    Pinch analysis: mag=%.3f(>%.1f?%s), acc=%.3f(>%.1f?%s), consec=%d, accum=%.3f%n",
                Math.abs(yoffset), gestureThreshold, largeMagnitude,
                acceleration, PINCH_ACCELERATION_THRESHOLD, highAcceleration,
                consecutiveVerticalScrolls, scrollAccumulator);
        
        // Return true if any criteria suggests pinch gesture
        return largeMagnitude || highAcceleration || rapidAccumulation;
    }
    
    /**
     * Resets pinch detection state.
     */
    private void resetPinchDetection() {
        consecutiveVerticalScrolls = 0;
        scrollAccumulator = 0;
        lastYOffset = 0;
    }
    
    /**
     * Handles trackpad pan gestures (two-finger drag).
     * Moves the camera in the opposite direction of finger movement.
     *
     * @param xoffset horizontal pan amount
     * @param yoffset vertical pan amount
     */
    private void handleTrackpadPan(double xoffset, double yoffset) {
        // Move camera in opposite direction of finger movement (natural feel)
        float deltaX = (float) -xoffset * trackpadPanSensitivity;
        float deltaY = (float) yoffset * trackpadPanSensitivity; // Flip Y for natural feel
        
        // Apply camera movement (handle both x and y, even if one is zero)
        if (Math.abs(deltaX) > 0.01f || Math.abs(deltaY) > 0.01f) {
            camera.setOffsetX(camera.getOffsetX() + deltaX);
            camera.setOffsetY(camera.getOffsetY() + deltaY);
        }
    }
    
    /**
     * Handles trackpad pinch zoom gestures.
     * Provides enhanced zoom sensitivity for pinch gestures.
     *
     * @param yoffset the zoom amount from pinch gesture
     */
    private void handleTrackpadZoom(double yoffset) {
        // Use configurable sensitivity for pinch gestures
        float zoomAmount = (float) yoffset * trackpadZoomSensitivity;
        
        // Zoom at mouse position
        camera.zoom((float) mouseX, (float) mouseY, zoomAmount);
    }
    
    /**
     * Handles traditional scroll wheel zoom.
     * Uses standard zoom sensitivity for mouse wheel.
     *
     * @param yoffset the scroll wheel amount
     */
    private void handleTraditionalZoom(double yoffset) {
        // Standard sensitivity for scroll wheel
        float zoomAmount = (float) yoffset * ZOOM_SENSITIVITY;
        
        // Zoom at mouse position
        camera.zoom((float) mouseX, (float) mouseY, zoomAmount);
    }

    /**
     * Starts camera dragging.
     */
    private void startCameraDrag() {
        cameraDragging = true;
        selectionDragging = false;
        isDraggingEntity = false;
        camera.startDrag((float) mouseX, (float) mouseY);
        
        // Break away from villager following when user drags camera
        uiManager.stopFollowing();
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
        uiManager.selectObject(villager);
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

        // Check for object selection using generic approach
        Selectable selectedObject = checkObjectSelection(worldX, worldY);
        if (selectedObject != null) {
            uiManager.selectObject(selectedObject);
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
     * Checks for farm selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected farm, or null if none
     */
    private Farm checkFarmSelection(float worldX, float worldY) {
        List<Village> villages = gameWorld.getVillages();

        for (Village village : villages) {
            for (com.example.societysim.world.Area area : village.getSubAreas()) {
                if (area instanceof Farm) {
                    Farm farm = (Farm) area;
                    if (farm.isInside(worldX, worldY)) {
                        return farm;
                    }
                }
            }
        }

        return null;
    }

    /**
     * Checks for farm plot selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected farm plot, or null if none
     */
    private FarmPlot checkFarmPlotSelection(float worldX, float worldY) {
        List<Village> villages = gameWorld.getVillages();

        for (Village village : villages) {
            for (com.example.societysim.world.Area area : village.getSubAreas()) {
                if (area instanceof Farm) {
                    Farm farm = (Farm) area;
                    FarmPlot plot = farm.findPlotAt(worldX, worldY);
                    if (plot != null) {
                        return plot;
                    }
                }
            }
        }

        return null;
    }

    /**
     * Checks for wall selection at the given world coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected wall, or null if none
     */
    private Wall checkWallSelection(float worldX, float worldY) {
        return gameWorld.findWallAt(worldX, worldY);
    }

    /**
     * Handles wall placement when in wall placement mode.
     */
    private void handleWallPlacement() {
        // Convert screen coordinates to world coordinates
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        // Check if there's already something at this location
        if (gameWorld.findWallAt(worldX, worldY) != null) {
            System.out.println("Cannot place wall: another wall already exists at this location");
            return;
        }

        // Snap to grid for better placement (optional)
        float gridSize = 10.0f;
        worldX = Math.round(worldX / gridSize) * gridSize;
        worldY = Math.round(worldY / gridSize) * gridSize;

        // Create and add new wall
        Wall newWall = new Wall(worldX, worldY);
        gameWorld.addWall(newWall);
        
        System.out.println("Wall placed at (" + worldX + ", " + worldY + ")");
    }

    /**
     * Toggles wall placement mode.
     */
    public void toggleWallPlacementMode() {
        wallPlacementMode = !wallPlacementMode;
        System.out.println("Wall placement mode: " + (wallPlacementMode ? "ON" : "OFF"));
        
        // Reset selection when entering wall placement mode
        if (wallPlacementMode) {
            uiManager.resetSelection();
        }
    }

    /**
     * Gets whether wall placement mode is active.
     *
     * @return true if wall placement mode is active
     */
    public boolean isWallPlacementMode() {
        return wallPlacementMode;
    }

    /**
     * Sets wall placement mode.
     *
     * @param enabled true to enable wall placement mode
     */
    public void setWallPlacementMode(boolean enabled) {
        wallPlacementMode = enabled;
        System.out.println("Wall placement mode: " + (wallPlacementMode ? "ON" : "OFF"));
    }

    /**
     * Checks for any selectable object at the given world coordinates.
     * Prioritizes selection based on object type hierarchy.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return the selected object, or null if none
     */
    private Selectable checkObjectSelection(float worldX, float worldY) {
        // Check in priority order (villagers first, then interactive objects)
        
        // Check for villager selection (highest priority)
        Villager selectedVillager = checkVillagerSelection(worldX, worldY);
        if (selectedVillager != null) {
            return selectedVillager;
        }

        // Check for tree selection
        Tree selectedTree = checkTreeSelection(worldX, worldY);
        if (selectedTree != null) {
            return selectedTree;
        }

        // Check for stone selection
        Stone selectedStone = checkStoneSelection(worldX, worldY);
        if (selectedStone != null) {
            return selectedStone;
        }

        // Check for wall selection
        Wall selectedWall = checkWallSelection(worldX, worldY);
        if (selectedWall != null) {
            return selectedWall;
        }

        // Check for farm plot selection (higher priority than farm)
        FarmPlot selectedFarmPlot = checkFarmPlotSelection(worldX, worldY);
        if (selectedFarmPlot != null) {
            return selectedFarmPlot;
        }

        // Check for farm selection
        Farm selectedFarm = checkFarmSelection(worldX, worldY);
        if (selectedFarm != null) {
            return selectedFarm;
        }

        // Check for building selection
        Building selectedBuilding = checkBuildingSelection(worldX, worldY);
        if (selectedBuilding != null) {
            return selectedBuilding;
        }

        // Check for village selection (lowest priority)
        Village selectedVillage = checkVillageSelection(worldX, worldY);
        if (selectedVillage != null) {
            return selectedVillage;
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
     * Public method to force tooltip update without requiring mouse movement.
     * This should be called regularly from the game loop to ensure tooltips
     * stay up-to-date with changing object states.
     */
    public void refreshTooltip() {
        updateTooltip();
    }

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

        // Check for tooltips on walls if no other tooltip
        if (currentTooltip == null) {
            Wall wall = gameWorld.findWallAt(worldX, worldY);
            if (wall != null) {
                currentTooltip = wall.createTooltip((float) mouseX, (float) mouseY);
            }
        }

        // Check for tooltips on farm plots if no other tooltip (higher priority than farms)
        if (currentTooltip == null) {
            FarmPlot farmPlot = checkFarmPlotSelection(worldX, worldY);
            if (farmPlot != null) {
                currentTooltip = farmPlot.createTooltip((float) mouseX, (float) mouseY);
            }
        }

        // Check for tooltips on farms if no other tooltip
        if (currentTooltip == null) {
            Farm farm = checkFarmSelection(worldX, worldY);
            if (farm != null) {
                currentTooltip = farm.createTooltip((float) mouseX, (float) mouseY);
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

        // Update UI manager with new tooltip (if UI manager exists)
        if (uiManager != null) {
            uiManager.setCurrentTooltip(currentTooltip);
        }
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
    
    /**
     * Sets the sensitivity for trackpad pan gestures.
     * Higher values make panning more responsive.
     *
     * @param sensitivity the pan sensitivity (default: 20.0f)
     */
    public void setTrackpadPanSensitivity(float sensitivity) {
        this.trackpadPanSensitivity = sensitivity;
    }
    
    /**
     * Sets the sensitivity for trackpad pinch zoom gestures.
     * Higher values make zoom more responsive.
     *
     * @param sensitivity the zoom sensitivity (default: 0.8f)
     */
    public void setTrackpadZoomSensitivity(float sensitivity) {
        this.trackpadZoomSensitivity = sensitivity;
    }
    
    /**
     * Sets the threshold for detecting pinch gestures vs scroll wheel.
     * Higher values require more aggressive gestures to trigger pinch zoom.
     *
     * @param threshold the gesture threshold (default: 2.0)
     */
    public void setGestureThreshold(double threshold) {
        this.gestureThreshold = threshold;
    }
    
    /**
     * Gets the current trackpad pan sensitivity.
     *
     * @return the pan sensitivity
     */
    public float getTrackpadPanSensitivity() {
        return trackpadPanSensitivity;
    }
    
    /**
     * Gets the current trackpad zoom sensitivity.
     *
     * @return the zoom sensitivity
     */
    public float getTrackpadZoomSensitivity() {
        return trackpadZoomSensitivity;
    }
    
    /**
     * Gets the current gesture threshold.
     *
     * @return the gesture threshold
     */
    public double getGestureThreshold() {
        return gestureThreshold;
    }
    
    /**
     * Forces all vertical scroll events to be treated as trackpad zoom.
     * Useful for testing when automatic pinch detection isn't working.
     *
     * @param force true to force trackpad zoom mode, false for automatic detection
     */
    public void setForceTrackpadZoomMode(boolean force) {
        this.forceTrackpadZoomMode = force;
        System.out.println("Force trackpad zoom mode: " + force);
    }
    
    /**
     * Gets whether force trackpad zoom mode is enabled.
     *
     * @return true if force mode is enabled
     */
    public boolean isForceTrackpadZoomMode() {
        return forceTrackpadZoomMode;
    }
}
