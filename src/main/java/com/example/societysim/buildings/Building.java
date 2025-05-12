package com.example.societysim.buildings;

import com.example.societysim.engine.ITickable;
import com.example.societysim.engine.Camera;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for all buildings.
 * Updated to implement IRenderable interface for unified rendering.
 */
public class Building implements ITickable, IRenderable {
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

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Simple quad vertices (relative to origin)
        return new float[] {
                0, 0, 0,                 // Top-left
                width, 0, 0,             // Top-right
                width, height, 0,        // Bottom-right
                0, height, 0             // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Two triangles forming a quad
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        return isSelected ? new Vector4f(0.0f, 1.0f, 1.0f, 1.0f) : color;
    }

    @Override
    public float[] getPosition() {
        return new float[] {x, y, 0.0f};
    }

    @Override
    public float[] getSize() {
        return new float[] {width, height, 0.0f};
    }



    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add a border for selected buildings
        if (isSelected) {
            renderer.renderOutline(x, y, width, height, borderColor, 2.0f);
        }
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
     * Sets the border color for this building.
     *
     * @param borderColor the new border color
     */
    public void setBorderColor(Vector4f borderColor) {
        this.borderColor = borderColor;
    }

    /**
     * Sets the text color for this building's name.
     *
     * @param textColor the new text color
     */
    public void setTextColor(Vector4f textColor) {
        this.textColor = textColor;
    }

    // Getters

    public String getName() { return name; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public Vector4f getColor() { return color; }
    public Vector4f getBorderColor() { return borderColor; }
    public Vector4f getTextColor() { return textColor; }
}