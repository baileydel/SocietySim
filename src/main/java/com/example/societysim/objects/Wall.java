package com.example.societysim.objects;

import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;

/**
 * Wall object that blocks entity movement.
 * Can be placed by the player to create barriers and structures.
 */
public class Wall implements IRenderable, Selectable {
    private float x, y;
    private float width, height;
    private Vector4f color;
    
    // Wall properties
    private static final float DEFAULT_WIDTH = 20.0f;
    private static final float DEFAULT_HEIGHT = 5.0f;
    private static final Vector4f DEFAULT_COLOR = new Vector4f(0.6f, 0.4f, 0.2f, 1.0f); // Brown color
    private static final Vector4f SELECTED_COLOR = new Vector4f(1.0f, 1.0f, 0.0f, 1.0f); // Yellow when selected
    
    /**
     * Creates a new wall at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public Wall(float x, float y) {
        this.x = x;
        this.y = y;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.color = new Vector4f(DEFAULT_COLOR);
    }
    
    /**
     * Creates a new wall with custom dimensions.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     */
    public Wall(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = new Vector4f(DEFAULT_COLOR);
    }
    
    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING; // Walls use building rendering
    }
    
    @Override
    public float[] getPosition() {
        return new float[]{x, y, 0.0f};
    }
    
    @Override
    public float[] getSize() {
        return new float[]{width, height};
    }
    
    @Override
    public Vector4f getColor(boolean selected) {
        return selected ? new Vector4f(SELECTED_COLOR) : new Vector4f(color);
    }
    
    @Override
    public float[] getVertices() {
        // Create a rectangle for the wall
        return new float[]{
            // Bottom-left
            0.0f, 0.0f, 0.0f,
            // Bottom-right
            width, 0.0f, 0.0f,
            // Top-right
            width, height, 0.0f,
            // Top-left
            0.0f, height, 0.0f
        };
    }
    
    @Override
    public int[] getIndices() {
        // Two triangles to form a rectangle
        return new int[]{
            0, 1, 2,  // First triangle
            0, 2, 3   // Second triangle
        };
    }
    
    @Override
    public void customRender(WorldRenderer renderer, boolean selected) {
        // Render wall outline when selected
        if (selected) {
            renderer.renderOutline(x - 2, y - 2, width + 4, height + 4, 
                                 SELECTED_COLOR, 2.0f);
        }
    }
    
    /**
     * Checks if a point is inside this wall (for collision detection).
     *
     * @param pointX the x-coordinate
     * @param pointY the y-coordinate
     * @return true if the point is inside the wall
     */
    public boolean contains(float pointX, float pointY) {
        return pointX >= x && pointX <= x + width &&
               pointY >= y && pointY <= y + height;
    }
    
    /**
     * Checks if this wall intersects with a rectangle (for collision detection).
     *
     * @param rectX the rectangle's x-coordinate
     * @param rectY the rectangle's y-coordinate
     * @param rectWidth the rectangle's width
     * @param rectHeight the rectangle's height
     * @return true if the wall intersects with the rectangle
     */
    public boolean intersects(float rectX, float rectY, float rectWidth, float rectHeight) {
        return !(rectX > x + width || rectX + rectWidth < x ||
                 rectY > y + height || rectY + rectHeight < y);
    }
    
    /**
     * Checks if a point is inside this wall for selection purposes.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return true if the point is inside the wall
     */
    public boolean isInside(float worldX, float worldY) {
        return contains(worldX, worldY);
    }
    
    /**
     * Creates a tooltip for this wall.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return the tooltip
     */
    public Tooltip createTooltip(float mouseX, float mouseY) {
        String text = String.format("Wall\nPosition: (%.1f, %.1f)\nSize: %.1fx%.1f", 
                                  x, y, width, height);
        return new Tooltip(mouseX, mouseY, text);
    }
    
    // Getters and setters
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    
    public void setX(float x) { this.x = x; }
    public void setY(float y) { this.y = y; }
    public void setWidth(float width) { this.width = width; }
    public void setHeight(float height) { this.height = height; }
    
    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }
    
    public void setSize(float width, float height) {
        this.width = width;
        this.height = height;
    }
    
    /**
     * Gets the bounds of this wall for collision detection.
     *
     * @return array containing [x, y, width, height]
     */
    public float[] getBounds() {
        return new float[]{x, y, width, height};
    }
    
    @Override
    public String toString() {
        return String.format("Wall[pos=(%.1f,%.1f), size=(%.1fx%.1f)]", x, y, width, height);
    }

    // Selectable implementation

    @Override
    public String getDisplayName() {
        return "Wall";
    }

    @Override
    public String getSelectionType() {
        return "Wall";
    }

    @Override
    public String getSelectionInfo() {
        return String.format("Position: (%.1f, %.1f) | Size: %.1fx%.1f", x, y, width, height);
    }
}