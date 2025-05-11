package com.example.societysim.buildings;

import com.example.societysim.engine.ITickable;
import com.example.societysim.engine.Camera;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for all buildings.
 * Updated for OpenGL rendering compatibility.
 */
public class Building implements ITickable {
    private final String name;
    private final float x, y, width, height;

    // Default colors for rendering
    private Vector4f color = new Vector4f(0.2f, 0.2f, 0.2f, 1.0f); // Dark gray
    private Vector4f borderColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // White
    private Vector4f textColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // White

    /**
     * Creates a new building.
     *
     * @param name the building name
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     */
    public Building(String name, double x, double y, double width, double height) {
        this.name = name;
        this.x = (float) x;
        this.y = (float) y;
        this.width = (float) width;
        this.height = (float) height;
    }

    @Override
    public void tick() {
        // Default implementation does nothing
    }

    /**
     * Checks if a point is inside this building.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the building
     */
    public boolean isInside(float worldX, float worldY) {
        return worldX >= x && worldX <= x + width &&
                worldY >= y && worldY <= y + height;
    }

    /**
     * Checks if the mouse is over this building.
     *
     * @param mouseX the mouse x-coordinate in screen space
     * @param mouseY the mouse y-coordinate in screen space
     * @param camera the camera for coordinate transforms
     * @return true if the mouse is over this building
     */
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);
        return isInside(worldX, worldY);
    }

    /**
     * Creates a tooltip for this building.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return a tooltip with building information
     */
    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Basic building info
        tooltip.addLine(name);
        tooltip.addLine(String.format("Size: %.0fx%.0f", width, height));

        return tooltip;
    }

    /**
     * Gets the vertices for rendering this building.
     *
     * @return a list of 4 vertices (x, y coordinates) for the building
     */
    public List<Vector2f> getVertices() {
        List<Vector2f> vertices = new ArrayList<>();

        // Rectangle vertices (counter-clockwise)
        vertices.add(new Vector2f(x, y));                 // Top-left
        vertices.add(new Vector2f(x + width, y));         // Top-right
        vertices.add(new Vector2f(x + width, y + height));// Bottom-right
        vertices.add(new Vector2f(x, y + height));        // Bottom-left

        return vertices;
    }

    /**
     * Gets the fill color for this building.
     *
     * @return the fill color as RGBA
     */
    public Vector4f getColor() {
        return color;
    }

    /**
     * Sets the fill color for this building.
     *
     * @param color the new color
     */
    public void setColor(Vector4f color) {
        this.color = color;
    }

    /**
     * Gets the border color for this building.
     *
     * @return the border color as RGBA
     */
    public Vector4f getBorderColor() {
        return borderColor;
    }

    /**
     * Sets the border color for this building.
     *
     * @param borderColor the new border color
     */
    public void setBorderColor(Vector4f borderColor) {
        this.borderColor = borderColor;
    }

    /**
     * Gets the text color for this building's name.
     *
     * @return the text color as RGBA
     */
    public Vector4f getTextColor() {
        return textColor;
    }

    /**
     * Sets the text color for this building's name.
     *
     * @param textColor the new text color
     */
    public void setTextColor(Vector4f textColor) {
        this.textColor = textColor;
    }

    // Getters for position and dimensions
    public String getName() { return name; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
}