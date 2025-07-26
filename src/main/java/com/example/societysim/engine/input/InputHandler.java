package com.example.societysim.engine.input;

import com.example.societysim.GameApp;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.rendering.DebugOverlay;
import com.example.societysim.rendering.RenderManager;
import com.example.societysim.ui.UIManager;
import com.example.societysim.world.GameWorld;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles keyboard input for the game with improved navigation controls.
 */
public class InputHandler {
    private Camera camera;
    private GameApp gameApp;
    private SimulationEngine engine;
    private UIManager uiManager;
    private DebugOverlay debugOverlay;
    private RenderManager renderManager;
    private GameWorld gameWorld;
    private MouseHandler mouseHandler;

    // Debug flags
    private boolean showProgressBars = true;
    private boolean showPaths = true;
    private boolean enableFrustumCulling = true;

    // Key state tracking
    private boolean[] keyPressed = new boolean[GLFW_KEY_LAST + 1];

    // Camera movement parameters
    private static final float CAMERA_MOVE_STEP = 10.0f;
    private static final float CAMERA_MOVE_STEP_FAST = 30.0f;
    private static final float CAMERA_ZOOM_FACTOR = 0.1f;

    // Smooth camera movement
    private boolean smoothMovement = true;
    private float currentXVelocity = 0.0f;
    private float currentYVelocity = 0.0f;
    private float movementAcceleration = 0.3f;
    private float movementDamping = 0.7f;
    private float maxVelocity = 15.0f;

    /**
     * Creates a new input handler.
     *
     * @param camera the camera to control
     * @param gameApp the main game application
     */
    public InputHandler(Camera camera, GameApp gameApp) {
        this.camera = camera;
        this.gameApp = gameApp;
    }

    /**
     * Sets the game components for handling game-specific input.
     */
    public void setGameComponents(SimulationEngine engine, UIManager uiManager, 
                                DebugOverlay debugOverlay, RenderManager renderManager, 
                                GameWorld gameWorld, MouseHandler mouseHandler) {
        this.engine = engine;
        this.uiManager = uiManager;
        this.debugOverlay = debugOverlay;
        this.renderManager = renderManager;
        this.gameWorld = gameWorld;
        this.mouseHandler = mouseHandler;
    }

    /**
     * Handles key input events from GLFW.
     *
     * @param window the GLFW window handle
     * @param key the key code
     * @param scancode the platform-specific scancode
     * @param action the key action (press, release, repeat)
     * @param mods the modifier keys
     */
    public void handleKeyInput(long window, int key, int scancode, int action, int mods) {
        // Update key state

        if (key < 0 || key >= keyPressed.length) {
            return; // Invalid key code
        }       if (action == GLFW_PRESS) {
            keyPressed[key] = true;
        } else if (action == GLFW_RELEASE) {
            keyPressed[key] = false;
        }

        // Handle game-specific key presses
        if (action == GLFW_PRESS) {
            handleGameKeyPress(key, mods);
        }

        // Handle camera movement keys (press and repeat)
        if (action == GLFW_PRESS || action == GLFW_REPEAT) {
            handleCameraMovement(key, mods, action);
        }
    }

    /**
     * Handles game-specific key presses.
     */
    private void handleGameKeyPress(int key, int mods) {
        switch (key) {
            case GLFW_KEY_P:
                // Toggle progress bars
                if (renderManager != null) {
                    showProgressBars = !showProgressBars;
                    System.out.println("Progress bars " + (showProgressBars ? "enabled" : "disabled"));
                    renderManager.getWorldRenderer().setShowProgressBars(showProgressBars);
                }
                break;

            case GLFW_KEY_T:
                // Toggle path rendering
                if (renderManager != null) {
                    showPaths = !showPaths;
                    System.out.println("Path rendering " + (showPaths ? "enabled" : "disabled"));
                    renderManager.getWorldRenderer().setShowPaths(showPaths);
                }
                break;

            case GLFW_KEY_C:
                // Toggle frustum culling
                if (renderManager != null) {
                    enableFrustumCulling = !enableFrustumCulling;
                    System.out.println("Frustum culling " + (enableFrustumCulling ? "enabled" : "disabled"));
                    renderManager.getWorldRenderer().setFrustumCulling(enableFrustumCulling);
                }
                break;

            case GLFW_KEY_SPACE:
                // Toggle pause state
                if (engine != null && uiManager != null) {
                    boolean paused = engine.togglePause();
                    uiManager.updateTimeControlVisibility(paused);
                    System.out.println("Game " + (paused ? "paused" : "resumed"));
                }
                break;

            case GLFW_KEY_1:
            case GLFW_KEY_2:
            case GLFW_KEY_3:
            case GLFW_KEY_4:
                // Speed control
                if (engine != null && uiManager != null) {
                    String speedLabel = engine.setSpeedMultiplier(key - GLFW_KEY_0);
                    if (speedLabel != null) {
                        uiManager.updateSpeedDisplay(speedLabel);
                        System.out.println("Game speed set to " + speedLabel);
                    }
                }
                break;

            case GLFW_KEY_F3:
                // Toggle debug info
                if (debugOverlay != null) {
                    boolean showingDebug = debugOverlay.toggleDebugInfo();
                    System.out.println("Debug overlay " + (showingDebug ? "enabled" : "disabled"));
                }
                break;

            case GLFW_KEY_F4:
                // Toggle detailed rendering stats
                if (debugOverlay != null) {
                    boolean showingDetails = debugOverlay.toggleRenderingDetails();
                    System.out.println("Detailed rendering stats " + (showingDetails ? "enabled" : "disabled"));
                }
                break;

            case GLFW_KEY_F5:
                // Toggle world stats
                if (debugOverlay != null) {
                    boolean showingWorldStats = debugOverlay.toggleWorldStats();
                    System.out.println("World stats " + (showingWorldStats ? "enabled" : "disabled"));
                }
                break;

            case GLFW_KEY_F6:
                // Toggle culling stats
                if (debugOverlay != null) {
                    boolean showingCullingStats = debugOverlay.toggleCullingStats();
                    System.out.println("Culling stats " + (showingCullingStats ? "enabled" : "disabled"));
                }
                break;

            case GLFW_KEY_F7:
                // Toggle trackpad zoom mode
                if (mouseHandler != null) {
                    boolean currentMode = mouseHandler.isForceTrackpadZoomMode();
                    mouseHandler.setForceTrackpadZoomMode(!currentMode);
                    System.out.println("Press F7 to toggle trackpad zoom mode (currently: " + 
                                     (mouseHandler.isForceTrackpadZoomMode() ? "FORCED" : "AUTO") + ")");
                }
                break;

            case GLFW_KEY_W:
                // Toggle wall placement mode (with Shift modifier)
                if (mouseHandler != null && (mods & GLFW_MOD_SHIFT) != 0) {
                    mouseHandler.toggleWallPlacementMode();
                }
                break;

            case GLFW_KEY_F8:
                // Show pathfinding statistics
                if (gameWorld != null && gameWorld.getPathfindingService() != null) {
                    System.out.println(gameWorld.getPathfindingService().getGridStatistics());
                    gameWorld.getPathfindingService().forceGridUpdate();
                }
                break;

            case GLFW_KEY_F:
                // Toggle camera following
                if (uiManager != null) {
                    uiManager.toggleVillagerFollowing();
                    boolean following = uiManager.isFollowingVillager();
                    System.out.println("Camera following " + (following ? "enabled" : "disabled"));
                }
                break;
        }
    }

    /**
     * Handles camera movement keys.
     */
    private void handleCameraMovement(int key, int mods, int action) {
        switch (key) {
            case GLFW_KEY_W:
                // Move camera up (only if not using for wall placement)
                if ((mods & GLFW_MOD_SHIFT) == 0 && !smoothMovement) {
                    float step = CAMERA_MOVE_STEP;
                    camera.setOffsetY(camera.getOffsetY() + step);
                }
                break;

            case GLFW_KEY_S:
                // Move camera down
                if (!smoothMovement) {
                    float step = (mods & GLFW_MOD_SHIFT) != 0 ? CAMERA_MOVE_STEP_FAST : CAMERA_MOVE_STEP;
                    camera.setOffsetY(camera.getOffsetY() - step);
                }
                break;

            case GLFW_KEY_A:
                // Move camera left
                if (!smoothMovement) {
                    float step = (mods & GLFW_MOD_SHIFT) != 0 ? CAMERA_MOVE_STEP_FAST : CAMERA_MOVE_STEP;
                    camera.setOffsetX(camera.getOffsetX() + step);
                }
                break;

            case GLFW_KEY_D:
                // Move camera right
                if (!smoothMovement) {
                    float step = (mods & GLFW_MOD_SHIFT) != 0 ? CAMERA_MOVE_STEP_FAST : CAMERA_MOVE_STEP;
                    camera.setOffsetX(camera.getOffsetX() - step);
                }
                break;

            case GLFW_KEY_EQUAL: // + key
            case GLFW_KEY_KP_ADD:
                // Zoom in
                zoomCamera(CAMERA_ZOOM_FACTOR);
                break;

            case GLFW_KEY_MINUS:
            case GLFW_KEY_KP_SUBTRACT:
                // Zoom out
                zoomCamera(-CAMERA_ZOOM_FACTOR);
                break;

            case GLFW_KEY_R:
                // Reset camera
                resetCamera();
                break;

            case GLFW_KEY_M:
                // Toggle smooth movement
                if (action == GLFW_PRESS) {
                    smoothMovement = !smoothMovement;
                    // Reset velocities when toggling
                    currentXVelocity = 0;
                    currentYVelocity = 0;
                }
                break;
        }
    }

    /**
     * Updates input handling per frame.
     * Call this each frame to handle continuous input.
     */
    public void update() {
        boolean shiftPressed = keyPressed[GLFW_KEY_LEFT_SHIFT] || keyPressed[GLFW_KEY_RIGHT_SHIFT];
        float moveSpeed = shiftPressed ? CAMERA_MOVE_STEP_FAST : CAMERA_MOVE_STEP;

        if (smoothMovement) {
            // Calculate acceleration based on key states
            float accX = 0, accY = 0;

            if (keyPressed[GLFW_KEY_W]) accY += movementAcceleration;
            if (keyPressed[GLFW_KEY_S]) accY -= movementAcceleration;
            if (keyPressed[GLFW_KEY_A]) accX += movementAcceleration;
            if (keyPressed[GLFW_KEY_D]) accX -= movementAcceleration;

            // Scale by moveSpeed factor
            accX *= moveSpeed;
            accY *= moveSpeed;

            // Apply acceleration to velocity
            currentXVelocity += accX;
            currentYVelocity += accY;

            // Apply damping when no keys are pressed
            if (accX == 0) currentXVelocity *= movementDamping;
            if (accY == 0) currentYVelocity *= movementDamping;

            // Limit maximum velocity
            float velocityMagnitude = (float) Math.sqrt(currentXVelocity * currentXVelocity +
                    currentYVelocity * currentYVelocity);
            if (velocityMagnitude > maxVelocity) {
                float scale = maxVelocity / velocityMagnitude;
                currentXVelocity *= scale;
                currentYVelocity *= scale;
            }

            // Stop completely below threshold
            if (Math.abs(currentXVelocity) < 0.01f) currentXVelocity = 0;
            if (Math.abs(currentYVelocity) < 0.01f) currentYVelocity = 0;

            // Apply velocity to camera position
            if (currentXVelocity != 0 || currentYVelocity != 0) {
                camera.setOffsetX(camera.getOffsetX() + currentXVelocity);
                camera.setOffsetY(camera.getOffsetY() + currentYVelocity);
            }
        } else {
            // Classic direct movement
            if (keyPressed[GLFW_KEY_W]) {
                camera.setOffsetY(camera.getOffsetY() + moveSpeed);
            }
            if (keyPressed[GLFW_KEY_S]) {
                camera.setOffsetY(camera.getOffsetY() - moveSpeed);
            }
            if (keyPressed[GLFW_KEY_A]) {
                camera.setOffsetX(camera.getOffsetX() + moveSpeed);
            }
            if (keyPressed[GLFW_KEY_D]) {
                camera.setOffsetX(camera.getOffsetX() - moveSpeed);
            }
        }
    }

    /**
     * Zooms the camera in or out.
     *
     * @param factor positive for zoom in, negative for zoom out
     */
    private void zoomCamera(float factor) {
        float currentScale = camera.getScale();
        float newScale = currentScale;

        if (factor > 0) {
            // Zoom in
            newScale *= (1.0f + factor);
        } else {
            // Zoom out
            newScale /= (1.0f - factor);
        }

        // Camera class now handles clamping scale values
        camera.setScale(newScale);
    }

    /**
     * Resets the camera to default position and scale.
     */
    private void resetCamera() {
        camera.setOffsetX(0);
        camera.setOffsetY(0);
        camera.setScale(1.0f);

        // Reset smooth movement velocities
        currentXVelocity = 0;
        currentYVelocity = 0;
    }

    /**
     * Toggles smooth movement mode.
     *
     * @param smooth true to enable smooth movement, false for instant movement
     */
    public void setSmoothMovement(boolean smooth) {
        this.smoothMovement = smooth;

        // Reset velocities when toggling
        if (!smooth) {
            currentXVelocity = 0;
            currentYVelocity = 0;
        }
    }

    /**
     * Checks if smooth movement is enabled.
     *
     * @return true if smooth movement is enabled
     */
    public boolean isSmoothMovement() {
        return smoothMovement;
    }
}