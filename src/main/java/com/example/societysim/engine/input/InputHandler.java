package com.example.societysim.engine.input;

import com.example.societysim.GameApp;
import com.example.societysim.engine.Camera;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles keyboard input for the game with improved navigation controls.
 */
public class InputHandler {
    private Camera camera;
    private GameApp gameApp;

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

        // Handle specific key presses
        if (action == GLFW_PRESS || action == GLFW_REPEAT) {
            switch (key) {
                case GLFW_KEY_W:
                    // Move camera up
                    if (!smoothMovement) {
                        float step = (mods & GLFW_MOD_SHIFT) != 0 ? CAMERA_MOVE_STEP_FAST : CAMERA_MOVE_STEP;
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