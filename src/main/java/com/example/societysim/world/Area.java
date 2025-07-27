package com.example.societysim.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a spatial area that can contain buildings and other areas.
 * Areas form a hierarchical structure where areas can contain sub-areas.
 */
public class Area {
    private String name;
    private float x, y;
    private float width, height;
    private BoundingBox boundingBox;
    
    // Container functionality
    private List<Area> subAreas;
    private Area parentArea;
    
    /**
     * Creates a new area with the specified bounds.
     *
     * @param name the name of the area
     * @param x the x-coordinate of the area
     * @param y the y-coordinate of the area
     * @param width the width of the area
     * @param height the height of the area
     */
    public Area(String name, float x, float y, float width, float height) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, width, height);
        
        this.subAreas = new ArrayList<>();
        this.parentArea = null;
    }
    
    /**
     * Adds a sub-area to this area.
     *
     * @param area the area to add
     */
    public void addSubArea(Area area) {
        if (area != null && !subAreas.contains(area)) {
            subAreas.add(area);
            area.setParentArea(this);
        }
    }
    
    /**
     * Removes a sub-area from this area.
     *
     * @param area the area to remove
     * @return true if the area was removed
     */
    public boolean removeSubArea(Area area) {
        if (subAreas.remove(area)) {
            area.setParentArea(null);
            return true;
        }
        return false;
    }
    
    
    /**
     * Checks if a point is within this area's bounds using the bounding box.
     *
     * @param pointX the x-coordinate
     * @param pointY the y-coordinate
     * @return true if the point is within bounds
     */
    public boolean contains(float pointX, float pointY) {
        return boundingBox.contains(pointX, pointY);
    }
    
    /**
     * Finds the deepest area that contains the given point.
     *
     * @param pointX the x-coordinate
     * @param pointY the y-coordinate
     * @return the deepest containing area, or null if point is not contained
     */
    public Area findDeepestAreaContaining(float pointX, float pointY) {
        if (!contains(pointX, pointY)) {
            return null;
        }
        
        // Check sub-areas first (deepest level)
        for (Area subArea : subAreas) {
            Area found = subArea.findDeepestAreaContaining(pointX, pointY);
            if (found != null) {
                return found;
            }
        }
        
        // If no sub-area contains the point, this area does
        return this;
    }
    
    // Getters and setters
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public float getX() {
        return x;
    }
    
    public void setX(float x) {
        this.x = x;
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, width, height);
    }
    
    public float getY() {
        return y;
    }
    
    public void setY(float y) {
        this.y = y;
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, width, height);
    }
    
    public float getWidth() {
        return width;
    }
    
    public void setWidth(float width) {
        this.width = width;
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, width, height);
    }
    
    public float getHeight() {
        return height;
    }
    
    public void setHeight(float height) {
        this.height = height;
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, width, height);
    }
    
    /**
     * Gets the size as a float (returns width for backward compatibility).
     * For square areas, width and height are the same.
     *
     * @return the width of the area
     */
    public float getSizeF() {
        return width;
    }
    
    public List<Area> getSubAreas() {
        return new ArrayList<>(subAreas);
    }
    
    /**
     * Gets the bounding box for this area.
     *
     * @return the bounding box
     */
    public BoundingBox getBoundingBox() {
        return boundingBox;
    }
    
    
    public Area getParentArea() {
        return parentArea;
    }
    
    private void setParentArea(Area parentArea) {
        this.parentArea = parentArea;
    }
    
    @Override
    public String toString() {
        return "Area{" +
                "name='" + name + '\'' +
                ", bounds=(" + x + "," + y + "," + width + "," + height + ")" +
                ", subAreas=" + subAreas.size() +
                '}';
    }
}