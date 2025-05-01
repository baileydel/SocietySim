package com.example.societysim.rendering;

import com.example.societysim.GameApp;
import com.example.societysim.engine.Camera;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles keyboard input for the game.
 */
public class InputHandler {
    private Camera camera;
    private GameApp gameApp;

    // Key state tracking
    private boolean[] keyPressed = new boolean[GLFW_KEY_LAST + 1];

    // Camera movement parameters
    private static final float CAMERA_MOVE_STEP = 10.0f;
    private static final float CAMERA_ZOOM_FACTOR = 0.1f;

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
        if (action == GLFW_PRESS) {
            keyPressed[key] = true;
        } else if (action == GLFW_RELEASE) {
            keyPressed[key] = false;
        }

        // Handle specific keys
        if (action == GLFW_PRESS || action == GLFW_REPEAT) {
            switch (key) {


                case GLFW_KEY_W:
                    // Move camera up
                    camera.setOffsetY(camera.getOffsetY() + CAMERA_MOVE_STEP);
                    break;

                case GLFW_KEY_S:
                    // Move camera down
                    camera.setOffsetY(camera.getOffsetY() - CAMERA_MOVE_STEP);
                    break;

                case GLFW_KEY_A:
                    // Move camera left
                    camera.setOffsetX(camera.getOffsetX() + CAMERA_MOVE_STEP);
                    break;

                case GLFW_KEY_D:
                    // Move camera right
                    camera.setOffsetX(camera.getOffsetX() - CAMERA_MOVE_STEP);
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
            }
        }
    }

    /**
     * Updates input handling per frame.
     * Call this each frame to handle continuous input.
     */
    public void update() {
        // Handle continuous key presses
        if (keyPressed[GLFW_KEY_W]) {
            camera.setOffsetY(camera.getOffsetY() + CAMERA_MOVE_STEP);
        }
        if (keyPressed[GLFW_KEY_S]) {
            camera.setOffsetY(camera.getOffsetY() - CAMERA_MOVE_STEP);
        }
        if (keyPressed[GLFW_KEY_A]) {
            camera.setOffsetX(camera.getOffsetX() + CAMERA_MOVE_STEP);
        }
        if (keyPressed[GLFW_KEY_D]) {
            camera.setOffsetX(camera.getOffsetX() - CAMERA_MOVE_STEP);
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

        // Clamp scale to reasonable values
        newScale = Math.max(0.1f, Math.min(10.0f, newScale));

        // Set new scale
        camera.setScale(newScale);
    }

    /**
     * Resets the camera to default position and scale.
     */
    private void resetCamera() {
        camera.setOffsetX(0);
        camera.setOffsetY(0);
        camera.setScale(1.0f);
    }
}