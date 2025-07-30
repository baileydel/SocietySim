package com.example.societysim.buildings;

import com.example.societysim.engine.Camera;
import com.example.societysim.engine.ITickable;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.world.Area;
import org.joml.Vector4f;

import java.util.List;

/**
 * Base class for all buildings.
 * Updated to implement IRenderable interface for unified rendering.
 * Now extends Area to provide spatial container functionality.
 */
public class Building extends Area implements ITickable, IRenderable, Selectable {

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
        super(name, (float) x, (float) y, (float) width, (float) height);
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
        return contains(worldX, worldY);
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
        tooltip.addLine(getName());
        tooltip.addLine(String.format("Size: %.0fx%.0f", getWidth(), getHeight()));

        return tooltip;
    }

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Simple quad vertices (relative to origin)
        return new float[] {
                0, 0, 0,                 // Top-left
                getWidth(), 0, 0,             // Top-right
                getWidth(), getHeight(), 0,        // Bottom-right
                0, getHeight(), 0             // Bottom-left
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
        return new float[] {getX(), getY(), 0.0f};
    }

    @Override
    public float[] getSize() {
        return new float[] {getWidth(), getHeight(), 0.0f};
    }



    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add a border for selected buildings
        if (isSelected) {
            renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), borderColor, 2.0f);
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

    // Getters (position/size inherited from Area)

    public Vector4f getColor() { return color; }
    public Vector4f getBorderColor() { return borderColor; }
    public Vector4f getTextColor() { return textColor; }

    /**
     * Checks if this building overlaps with another building.
     *
     * @param other the other building to check against
     * @return true if the buildings overlap
     */
    public boolean overlaps(Building other) {
        if (other == null || other == this) {
            return false;
        }

        // Check if rectangles overlap using standard AABB (Axis-Aligned Bounding Box) collision
        return (getX() < other.getX() + other.getWidth() &&
                getX() + getWidth() > other.getX() &&
                getY() < other.getY() + other.getHeight() &&
                getY() + getHeight() > other.getY());
    }

    /**
     * Checks if this building would overlap with any building in the given list.
     *
     * @param buildings the list of buildings to check against
     * @return true if this building would overlap with any building in the list
     */
    public boolean overlapsWithAny(List<Building> buildings) {
        if (buildings == null) {
            return false;
        }

        for (Building building : buildings) {
            if (overlaps(building)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if a building at the specified position and size would overlap with this building.
     *
     * @param x the x-coordinate of the potential building
     * @param y the y-coordinate of the potential building
     * @param width the width of the potential building
     * @param height the height of the potential building
     * @return true if there would be an overlap
     */
    public boolean wouldOverlap(float x, float y, float width, float height) {
        return (getX() < x + width &&
                getX() + getWidth() > x &&
                getY() < y + height &&
                getY() + getHeight() > y);
    }

    // Selectable implementation

    @Override
    public String getDisplayName() {
        return getName();
    }

    @Override
    public String getSelectionType() {
        return "Building";
    }

    @Override
    public String getSelectionInfo() {
        return String.format("Position: (%.0f, %.0f) | Size: %.0fx%.0f", getX(), getY(), getWidth(), getHeight());
    }
}