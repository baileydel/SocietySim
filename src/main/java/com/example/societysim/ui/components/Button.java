package com.example.societysim.ui.components;

import com.example.societysim.engine.Camera;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * A simple UI button that can be clicked and performs an action.
 */
public class Button {
    private float x, y;
    private float width, height;
    private String text;
    private boolean isHovered = false;
    private boolean isPressed = false;
    
    // Button colors
    private Vector4f normalColor = new Vector4f(0.3f, 0.3f, 0.3f, 0.8f);
    private Vector4f hoverColor = new Vector4f(0.4f, 0.4f, 0.4f, 0.9f);
    private Vector4f pressedColor = new Vector4f(0.2f, 0.2f, 0.2f, 1.0f);
    private Vector4f textColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private Vector4f borderColor = new Vector4f(0.5f, 0.5f, 0.5f, 1.0f);
    
    // Click handler
    private Runnable clickAction;
    
    /**
     * Creates a new button.
     *
     * @param x the x-coordinate (screen space)
     * @param y the y-coordinate (screen space)
     * @param width the button width
     * @param height the button height
     * @param text the button text
     * @param clickAction the action to perform when clicked
     */
    public Button(float x, float y, float width, float height, String text, Runnable clickAction) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.text = text;
        this.clickAction = clickAction;
    }
    
    /**
     * Checks if the button contains the given point.
     *
     * @param pointX the x-coordinate (screen space)
     * @param pointY the y-coordinate (screen space)
     * @return true if the point is inside the button
     */
    public boolean contains(double pointX, double pointY) {
        return pointX >= x && pointX <= x + width &&
               pointY >= y && pointY <= y + height;
    }
    
    /**
     * Updates the button state based on mouse position.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return true if the mouse is over the button
     */
    public boolean update(double mouseX, double mouseY) {
        boolean wasHovered = isHovered;
        isHovered = contains(mouseX, mouseY);
        
        // Return true if hover state changed
        return wasHovered != isHovered;
    }
    
    /**
     * Handles a mouse press event.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return true if the press was on this button
     */
    public boolean onMousePressed(double mouseX, double mouseY) {
        if (contains(mouseX, mouseY)) {
            isPressed = true;
            return true;
        }
        return false;
    }
    
    /**
     * Handles a mouse release event.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return true if the click was completed on this button
     */
    public boolean onMouseReleased(double mouseX, double mouseY) {
        if (isPressed) {
            isPressed = false;
            
            // If released inside the button, trigger the click action
            if (contains(mouseX, mouseY)) {
                onClick();
                return true;
            }
        }
        return false;
    }
    
    /**
     * Called when the button is clicked.
     */
    public void onClick() {
        if (clickAction != null) {
            clickAction.run();
        }
    }
    
    /**
     * Gets the current button color based on its state.
     *
     * @return the current color
     */
    public Vector4f getCurrentColor() {
        if (isPressed) {
            return pressedColor;
        } else if (isHovered) {
            return hoverColor;
        } else {
            return normalColor;
        }
    }
    
    // Getters and setters
    
    public float getX() {
        return x;
    }
    
    public void setX(float x) {
        this.x = x;
    }
    
    public float getY() {
        return y;
    }
    
    public void setY(float y) {
        this.y = y;
    }
    
    public float getWidth() {
        return width;
    }
    
    public void setWidth(float width) {
        this.width = width;
    }
    
    public float getHeight() {
        return height;
    }
    
    public void setHeight(float height) {
        this.height = height;
    }
    
    public String getText() {
        return text;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    public Vector4f getTextColor() {
        return textColor;
    }
    
    public void setTextColor(Vector4f textColor) {
        this.textColor = textColor;
    }
    
    public Vector4f getBorderColor() {
        return borderColor;
    }
    
    public void setBorderColor(Vector4f borderColor) {
        this.borderColor = borderColor;
    }
    
    public boolean isHovered() {
        return isHovered;
    }
    
    public boolean isPressed() {
        return isPressed;
    }
}