package com.example.societysim.engine;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Camera system for OpenGL rendering that handles projection,
 * transformations, and coordinate mapping with improved mouse control.
 */
public class Camera {
    // Transformation matrices
    private Matrix4f projectionMatrix;
    private Matrix4f viewMatrix;
    private Matrix4f modelMatrix;

    // Camera position and settings
    private float offsetX = 0, offsetY = 0;
    private float scale = 1.0f;

    // Viewport dimensions
    private int viewportWidth;
    private int viewportHeight;

    // Drag state
    private float lastDragX = 0, lastDragY = 0;
    private boolean dragging = false;

    // Zoom constraints and behavior settings
    private static final float MIN_ZOOM = 0.1f;
    private static final float MAX_ZOOM = 10.0f;
    private static final float ZOOM_SPEED = 0.15f;

    // Drag constraints
    private float minOffsetX = Float.MIN_VALUE;
    private float maxOffsetX = Float.MAX_VALUE;
    private float minOffsetY = Float.MIN_VALUE;
    private float maxOffsetY = Float.MAX_VALUE;
    private boolean constrainDragging = false;

    /**
     * Creates a camera with default viewport dimensions.
     */
    public Camera() {
        this(800, 600);
    }

    /**
     * Creates a camera with specified viewport dimensions.
     *
     * @param viewportWidth the viewport width in pixels
     * @param viewportHeight the viewport height in pixels
     */
    public Camera(int viewportWidth, int viewportHeight) {
        this.viewportWidth = viewportWidth;
        this.viewportHeight = viewportHeight;

        // Initialize matrices
        projectionMatrix = new Matrix4f();
        viewMatrix = new Matrix4f();
        modelMatrix = new Matrix4f();

        // Set up orthographic projection
        updateProjectionMatrix();
    }

    /**
     * Updates the projection matrix based on viewport dimensions.
     */
    private void updateProjectionMatrix() {
        projectionMatrix.identity();
        projectionMatrix.ortho(
                0, viewportWidth,  // left, right
                viewportHeight, 0, // bottom, top (flipped to match screen coordinates)
                -1.0f, 1.0f        // near, far
        );
    }

    /**
     * Updates the viewport dimensions.
     *
     * @param width the new viewport width
     * @param height the new viewport height
     */
    public void updateViewport(int width, int height) {
        this.viewportWidth = width;
        this.viewportHeight = height;
        updateProjectionMatrix();
    }

    /**
     * Starts dragging the camera view.
     *
     * @param mouseX the x-coordinate of the mouse
     * @param mouseY the y-coordinate of the mouse
     */
    public void startDrag(float mouseX, float mouseY) {
        dragging = true;
        lastDragX = mouseX;
        lastDragY = mouseY;
    }

    /**
     * Updates camera position during dragging.
     *
     * @param mouseX the current x-coordinate of the mouse
     * @param mouseY the current y-coordinate of the mouse
     */
    public void drag(float mouseX, float mouseY) {
        if (dragging) {
            float dx = (mouseX - lastDragX) / scale;
            float dy = (mouseY - lastDragY) / scale;

            float newOffsetX = offsetX + dx;
            float newOffsetY = offsetY + dy;

            // Apply constraints if enabled
            if (constrainDragging) {
                newOffsetX = Math.max(minOffsetX, Math.min(maxOffsetX, newOffsetX));
                newOffsetY = Math.max(minOffsetY, Math.min(maxOffsetY, newOffsetY));
            }

            offsetX = newOffsetX;
            offsetY = newOffsetY;

            lastDragX = mouseX;
            lastDragY = mouseY;
        }
    }

    /**
     * Ends the camera drag operation.
     */
    public void endDrag() {
        dragging = false;
    }

    /**
     * Zooms the camera view centered on the mouse position.
     * This implementation guarantees that the world point under the cursor stays fixed.
     *
     * @param mouseX the x-coordinate of the mouse (zoom center)
     * @param mouseY the y-coordinate of the mouse (zoom center)
     * @param amount the zoom amount (positive for zoom in, negative for zoom out)
     */
    public void zoom(float mouseX, float mouseY, float amount) {
        if (amount == 0) return;

        // Calculate zoom direction and factor
        float zoomFactor;
        if (amount > 0) {
            zoomFactor = 1.0f + ZOOM_SPEED; // Zoom in
        } else {
            zoomFactor = 1.0f / (1.0f + ZOOM_SPEED); // Zoom out
        }

        // Calculate world position under mouse before zoom
        float worldX = (mouseX - offsetX * scale) / scale;
        float worldY = (mouseY - offsetY * scale) / scale;

        // Calculate new scale with limits
        float newScale = scale * zoomFactor;
        newScale = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newScale));

        // Set the new scale
        scale = newScale;

        // Calculate the new offset to keep worldX,worldY under the mouse
        offsetX = (mouseX - worldX * scale) / scale;
        offsetY = (mouseY - worldY * scale) / scale;
    }

    /**
     * Applies the camera transformation for world rendering.
     * Call this before rendering world objects.
     */
    public void applyTransform() {
        // Update view matrix - this must match our coordinate conversion formulas
        viewMatrix.identity()
                .translate(new Vector3f(offsetX * scale, offsetY * scale, 0))
                .scale(new Vector3f(scale, scale, 1.0f));
    }

    /**
     * Resets transformation for UI rendering.
     * Call this before rendering UI elements.
     */
    public void resetTransform() {
        viewMatrix.identity();
    }

    /**
     * Gets the combined projection-view-model matrix.
     *
     * @return the combined matrix
     */
    public Matrix4f getTransformMatrix() {
        return new Matrix4f(projectionMatrix).mul(viewMatrix).mul(modelMatrix);
    }

    /**
     * Converts screen (viewport) coordinates to world coordinates.
     *
     * @param screenX the x-coordinate in screen space
     * @return the x-coordinate in world space
     */
    public float screenToWorldX(float screenX) {
        return (screenX - offsetX * scale) / scale;
    }

    /**
     * Converts screen (viewport) coordinates to world coordinates.
     *
     * @param screenY the y-coordinate in screen space
     * @return the y-coordinate in world space
     */
    public float screenToWorldY(float screenY) {
        return (screenY - offsetY * scale) / scale;
    }

    /**
     * Converts world coordinates to screen (viewport) coordinates.
     *
     * @param worldX the x-coordinate in world space
     * @return the x-coordinate in screen space
     */
    public float worldToScreenX(float worldX) {
        return worldX * scale + offsetX * scale;
    }

    /**
     * Converts world coordinates to screen (viewport) coordinates.
     *
     * @param worldY the y-coordinate in world space
     * @return the y-coordinate in screen space
     */
    public float worldToScreenY(float worldY) {
        return worldY * scale + offsetY * scale;
    }

    /**
     * Sets camera drag constraints.
     *
     * @param minX minimum X offset
     * @param minY minimum Y offset
     * @param maxX maximum X offset
     * @param maxY maximum Y offset
     */
    public void setDragConstraints(float minX, float minY, float maxX, float maxY) {
        this.minOffsetX = minX;
        this.minOffsetY = minY;
        this.maxOffsetX = maxX;
        this.maxOffsetY = maxY;
        this.constrainDragging = true;
    }

    /**
     * Disables camera drag constraints.
     */
    public void clearDragConstraints() {
        this.constrainDragging = false;
    }

    /**
     * Sets the X offset of the camera.
     *
     * @param offsetX the new X offset
     */
    public void setOffsetX(float offsetX) {
        this.offsetX = offsetX;
    }

    /**
     * Sets the Y offset of the camera.
     *
     * @param offsetY the new Y offset
     */
    public void setOffsetY(float offsetY) {
        this.offsetY = offsetY;
    }

    /**
     * Sets the scale (zoom) factor of the camera.
     *
     * @param scale the new scale factor
     */
    public void setScale(float scale) {
        this.scale = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, scale));
    }

    // Getters

    public float getOffsetX() {
        return offsetX;
    }

    public float getOffsetY() {
        return offsetY;
    }

    public float getScale() {
        return scale;
    }

    public Matrix4f getProjectionMatrix() {
        return projectionMatrix;
    }

    public Matrix4f getViewMatrix() {
        return viewMatrix;
    }

    public Matrix4f getModelMatrix() {
        return modelMatrix;
    }

    public boolean isDragging() {
        return dragging;
    }
}