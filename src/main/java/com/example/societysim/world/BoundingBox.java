package com.example.societysim.world;

/**
 * A 2D bounding box for collision detection and spatial queries.
 * Represents a rectangle defined by minimum and maximum coordinates.
 */
public class BoundingBox {
    private final float minX;
    private final float minY;
    private final float maxX;
    private final float maxY;

    /**
     * Creates a bounding box with the specified coordinates.
     *
     * @param minX the minimum x-coordinate
     * @param minY the minimum y-coordinate
     * @param maxX the maximum x-coordinate
     * @param maxY the maximum y-coordinate
     */
    public BoundingBox(float minX, float minY, float maxX, float maxY) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
    }

    /**
     * Creates a bounding box from position and size.
     *
     * @param x the x-coordinate of the top-left corner
     * @param y the y-coordinate of the top-left corner
     * @param width the width of the bounding box
     * @param height the height of the bounding box
     * @return a new BoundingBox
     */
    public static BoundingBox fromPositionAndSize(float x, float y, float width, float height) {
        return new BoundingBox(x, y, x + width, y + height);
    }

    /**
     * Tests if this bounding box intersects with another bounding box.
     *
     * @param other the other bounding box to test against
     * @return true if the bounding boxes intersect, false otherwise
     */
    public boolean intersects(BoundingBox other) {
        return !(this.maxX < other.minX || 
                 this.minX > other.maxX || 
                 this.maxY < other.minY || 
                 this.minY > other.maxY);
    }

    /**
     * Tests if this bounding box contains a point.
     *
     * @param x the x-coordinate of the point
     * @param y the y-coordinate of the point
     * @return true if the point is inside this bounding box
     */
    public boolean contains(float x, float y) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY;
    }

    /**
     * Tests if this bounding box completely contains another bounding box.
     *
     * @param other the other bounding box
     * @return true if this bounding box completely contains the other
     */
    public boolean contains(BoundingBox other) {
        return this.minX <= other.minX && 
               this.minY <= other.minY && 
               this.maxX >= other.maxX && 
               this.maxY >= other.maxY;
    }

    /**
     * Gets the minimum x-coordinate.
     *
     * @return the minimum x-coordinate
     */
    public float getMinX() {
        return minX;
    }

    /**
     * Gets the minimum y-coordinate.
     *
     * @return the minimum y-coordinate
     */
    public float getMinY() {
        return minY;
    }

    /**
     * Gets the maximum x-coordinate.
     *
     * @return the maximum x-coordinate
     */
    public float getMaxX() {
        return maxX;
    }

    /**
     * Gets the maximum y-coordinate.
     *
     * @return the maximum y-coordinate
     */
    public float getMaxY() {
        return maxY;
    }

    /**
     * Gets the width of the bounding box.
     *
     * @return the width
     */
    public float getWidth() {
        return maxX - minX;
    }

    /**
     * Gets the height of the bounding box.
     *
     * @return the height
     */
    public float getHeight() {
        return maxY - minY;
    }

    /**
     * Gets the center x-coordinate of the bounding box.
     *
     * @return the center x-coordinate
     */
    public float getCenterX() {
        return (minX + maxX) * 0.5f;
    }

    /**
     * Gets the center y-coordinate of the bounding box.
     *
     * @return the center y-coordinate
     */
    public float getCenterY() {
        return (minY + maxY) * 0.5f;
    }

    @Override
    public String toString() {
        return String.format("BoundingBox[%.2f, %.2f, %.2f, %.2f]", minX, minY, maxX, maxY);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        BoundingBox that = (BoundingBox) obj;
        return Float.compare(that.minX, minX) == 0 &&
               Float.compare(that.minY, minY) == 0 &&
               Float.compare(that.maxX, maxX) == 0 &&
               Float.compare(that.maxY, maxY) == 0;
    }

    @Override
    public int hashCode() {
        int result = Float.hashCode(minX);
        result = 31 * result + Float.hashCode(minY);
        result = 31 * result + Float.hashCode(maxX);
        result = 31 * result + Float.hashCode(maxY);
        return result;
    }
}