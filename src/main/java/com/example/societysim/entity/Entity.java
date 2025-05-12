package com.example.societysim.entity;

import com.example.societysim.ai.BehaviorRegistry;
import com.example.societysim.ui.ITooltipProvider;
import com.example.societysim.engine.ITickable;

import com.example.societysim.ai.Brain;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.engine.Camera;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Base game entity. Tracks unique ID, position, inventory, basic movement,
 * path history, and per-tick lifecycle, including predicted future path.
 * Implements ITooltipProvider for consistent tooltip behavior.
 */
public abstract class Entity implements ITickable, ITooltipProvider, IRenderable {
    private static long nextId = 0;
    private final long id;
    protected float x, y;

    // Basic movement
    protected float speed = 1.0f;
    protected float targetX, targetY;

    // Shared inventory for all entities
    protected final Inventory inventory = new Inventory();

    // AI brain
    protected Brain brain;

    // History of past positions for rendering
    private final List<Vector2f> path = new ArrayList<>();
    private static final int MAX_PATH_POINTS = 100; // Limit path length for rendering efficiency

    // Visual properties
    protected Vector4f color = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // Default white
    protected Vector4f selectedColor = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f); // Gold for selection

    // Path rendering properties
    protected Vector4f pathColor = new Vector4f(0.7f, 0.7f, 0.7f, 0.5f); // Light gray, semi-transparent
    protected Vector4f futurePathColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.3f); // Darker gray, more transparent

    /**
     * Construct at given coordinates and record starting position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public Entity(double x, double y) {
        this.id = nextId++;
        this.x = (float) x;
        this.y = (float) y;
        this.targetX = this.x;
        this.targetY = this.y;
        path.add(new Vector2f(this.x, this.y));

        // Initialize brain
        this.brain = new Brain(this);

        // Register default behaviors
        BehaviorRegistry.registerBehaviors(this, brain);
    }

    /** Unique identifier. */
    public long getId() { return id; }

    /** Current X coordinate. */
    public float getX() { return x; }

    /** Current Y coordinate. */
    public float getY() { return y; }

    /**
     * Gets the target X-coordinate for this entity's movement.
     *
     * @return the target X-coordinate
     */
    public float getTargetX() {
        return targetX;
    }

    /**
     * Gets the target Y-coordinate for this entity's movement.
     *
     * @return the target Y-coordinate
     */
    public float getTargetY() {
        return targetY;
    }

    /**
     * Teleport to new coordinates and record in history.
     *
     * @param x the new x-coordinate
     * @param y the new y-coordinate
     */
    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;

        // Add to path history
        path.add(new Vector2f(x, y));

        // Limit path length
        if (path.size() > MAX_PATH_POINTS) {
            path.remove(0);
        }
    }

    /** Access the entity's inventory. */
    public Inventory getInventory() { return inventory; }

    /**
     * Command the entity to move toward (tx,ty).
     *
     * @param tx the target x-coordinate
     * @param ty the target y-coordinate
     */
    public void moveTo(double tx, double ty) {
        this.targetX = (float) tx;
        this.targetY = (float) ty;
    }

    /** Configure movement speed per tick. */
    public void setSpeed(float speed) { this.speed = speed; }

    /** Get the current movement speed. */
    public float getSpeed() { return speed; }

    /**
     * Apply one tick of default movement toward target and record new position.
     * Subclasses should call this within tick() to enable basic movement.
     */
    public void applyMovement() {
        float dx = targetX - x;
        float dy = targetY - y;
        float dist = (float) Math.hypot(dx, dy);

        if (dist <= speed) {
            setPosition(targetX, targetY);
        } else {
            float newX = x + speed * dx / dist;
            float newY = y + speed * dy / dist;
            setPosition(newX, newY);
        }
    }

    /**
     * Gets the path history for rendering.
     *
     * @return the path history as a list of points
     */
    public List<Vector2f> getPath() {
        return new ArrayList<>(path);
    }

    /**
     * Compute a simple straight-line future path from current pos to target,
     * sampled at each speed-interval tick.
     *
     * @return a list of future path points
     */
    public List<Vector2f> computeFuturePath() {
        List<Vector2f> future = new ArrayList<>();
        float fx = x, fy = y;
        float dx = targetX - fx;
        float dy = targetY - fy;
        float dist = (float) Math.hypot(dx, dy);

        if (dist == 0) return future;

        int steps = (int) Math.ceil(dist / speed);
        float stepX = dx / steps;
        float stepY = dy / steps;

        for (int i = 1; i <= steps; i++) {
            future.add(new Vector2f(fx + stepX * i, fy + stepY * i));
        }

        return future;
    }

    /**
     * Gets the color for this entity.
     *
     * @param isSelected whether the entity is selected
     * @return the color as RGBA
     */
    @Override
    public Vector4f getColor(boolean isSelected) {
        if (isSelected) {
            return selectedColor;
        }
        return color;
    }

    /**
     * Sets the color for this entity.
     *
     * @param color the new color
     */
    public void setColor(Vector4f color) {
        this.color = color;
    }

    /**
     * Gets the color for rendering the path history.
     *
     * @return the path color as RGBA
     */
    public Vector4f getPathColor() {
        return pathColor;
    }

    /**
     * Gets the color for rendering the future path.
     *
     * @return the future path color as RGBA
     */
    public Vector4f getFuturePathColor() {
        return futurePathColor;
    }

    /**
     * Checks if a point is inside this entity.
     * This is a basic implementation that should be overridden by subclasses
     * to provide more specific collision detection.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the entity
     */
    public boolean isInside(float worldX, float worldY) {
        // Default implementation checks a simple square area around the entity
        float size = 10.0f; // Default size if not specified by subclass
        return worldX >= x && worldX <= x + size &&
                worldY >= y && worldY <= y + size;
    }

    /**
     * Gets the brain that controls this entity's AI.
     *
     * @return the brain
     */
    public Brain getBrain() {
        return brain;
    }

    /**
     * Per-tick update logic. Updates the brain and then lets subclasses
     * implement specific behavior.
     */
    @Override
    public void tick() {
        // Update the brain first
        if (brain != null) {
            brain.update();
        }
    }

    /**
     * ITooltipProvider implementation:
     * Default implementation that checks if mouse is over this entity.
     */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        return isInside(worldX, worldY);
    }

    /**
     * ITooltipProvider implementation:
     * Create a basic tooltip with entity information.
     * Subclasses should override to provide specific tooltip content.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        // Create a basic tooltip with entity ID
        return new Tooltip((float) mouseX + 10, (float) mouseY)
                .addLine("Entity #" + id);
    }

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Provide default vertices (simple quad)
        float size = getSize()[0]; // Use consistent size from getSize
        return new float[] {
                0, 0, 0,           // Top-left
                size, 0, 0,        // Top-right
                size, size, 0,     // Bottom-right
                0, size, 0         // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Default indices for a quad (two triangles)
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public float[] getPosition() {
        return new float[] {x, y, 0.0f};
    }

    @Override
    public float[] getSize() {
        // Default size for generic entities - subclasses should override
        float size = 10.0f;
        return new float[] {size, size, 0.0f};
    }

    @Override
    public RenderableType getType() {
        return RenderableType.ENTITY;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Default implementation just adds a selection outline if selected
        if (isSelected) {
            // Get entity size from the getSize method
            float[] size = getSize();
            renderer.renderOutline(x, y, size[0], size[1], selectedColor, 2.0f);
        }
    }
}