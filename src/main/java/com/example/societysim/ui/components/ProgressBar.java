package com.example.societysim.ui.components;

import com.example.societysim.rendering.RenderUtils;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * A reusable progress bar UI component.
 * Can be used for task progress, health bars, loading indicators, etc.
 */
public class ProgressBar {
    private float x, y;
    private float width, height;
    private float progress; // 0.0 to 1.0
    private Vector4f backgroundColor;
    private Vector4f fillColor;
    private Vector4f borderColor;
    private boolean showBorder;
    private float borderWidth = 1.0f;
    
    /**
     * Creates a new progress bar.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate  
     * @param width the width
     * @param height the height
     */
    public ProgressBar(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.progress = 0.0f;
        
        // Default colors
        this.backgroundColor = new Vector4f(0.2f, 0.2f, 0.2f, 0.8f); // Dark gray background
        this.fillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.9f); // Green fill
        this.borderColor = new Vector4f(1.0f, 1.0f, 1.0f, 0.8f); // White border
        this.showBorder = false;
    }
    
    /**
     * Creates a new progress bar with custom colors.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param backgroundColor the background color
     * @param fillColor the fill color
     */
    public ProgressBar(float x, float y, float width, float height, 
                      Vector4f backgroundColor, Vector4f fillColor) {
        this(x, y, width, height);
        this.backgroundColor = backgroundColor;
        this.fillColor = fillColor;
    }
    
    /**
     * Renders the progress bar using the provided transform matrix.
     *
     * @param transformMatrix the projection-view matrix
     */
    public void render(Matrix4f transformMatrix) {
        // Render using RenderUtils
        RenderUtils.renderProgressBar(
            x, y, width, height,
            progress, backgroundColor, fillColor,
            transformMatrix
        );
        
        // Render border if enabled
        if (showBorder) {
            RenderUtils.renderOutline(
                x, y, width, height,
                borderColor, transformMatrix, borderWidth
            );
        }
    }
    
    /**
     * Updates the progress value.
     *
     * @param progress the progress value (0.0 to 1.0)
     */
    public void setProgress(float progress) {
        this.progress = Math.max(0.0f, Math.min(1.0f, progress));
    }
    
    /**
     * Gets the current progress value.
     *
     * @return the progress value (0.0 to 1.0)
     */
    public float getProgress() {
        return progress;
    }
    
    /**
     * Sets the position of the progress bar.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }
    
    /**
     * Sets the size of the progress bar.
     *
     * @param width the width
     * @param height the height
     */
    public void setSize(float width, float height) {
        this.width = width;
        this.height = height;
    }
    
    /**
     * Sets the background color.
     *
     * @param backgroundColor the background color
     */
    public void setBackgroundColor(Vector4f backgroundColor) {
        this.backgroundColor = backgroundColor;
    }
    
    /**
     * Sets the fill color.
     *
     * @param fillColor the fill color
     */
    public void setFillColor(Vector4f fillColor) {
        this.fillColor = fillColor;
    }
    
    /**
     * Sets the border color and enables border rendering.
     *
     * @param borderColor the border color
     * @param borderWidth the border width
     */
    public void setBorder(Vector4f borderColor, float borderWidth) {
        this.borderColor = borderColor;
        this.borderWidth = borderWidth;
        this.showBorder = true;
    }
    
    /**
     * Disables border rendering.
     */
    public void hideBorder() {
        this.showBorder = false;
    }
    
    /**
     * Checks if the progress bar is full.
     *
     * @return true if progress is 1.0
     */
    public boolean isFull() {
        return progress >= 1.0f;
    }
    
    /**
     * Checks if the progress bar is empty.
     *
     * @return true if progress is 0.0
     */
    public boolean isEmpty() {
        return progress <= 0.0f;
    }
    
    // Getters
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public Vector4f getBackgroundColor() { return backgroundColor; }
    public Vector4f getFillColor() { return fillColor; }
    public Vector4f getBorderColor() { return borderColor; }
    public boolean isShowingBorder() { return showBorder; }
    public float getBorderWidth() { return borderWidth; }
}