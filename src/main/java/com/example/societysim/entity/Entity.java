package com.example.societysim.entity;

import com.example.societysim.Inventory;
import com.example.societysim.ITooltipProvider;
import com.example.societysim.Tickable;
import com.example.societysim.Tooltip;
import com.example.societysim.engine.Camera;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.geometry.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Base game entity. Tracks unique ID, position, inventory, basic movement,
 * path history, and per-tick lifecycle, including predicted future path.
 * Implements ITooltipProvider for consistent tooltip behavior.
 */
public abstract class Entity implements Tickable, ITooltipProvider {
    private static long nextId = 0;
    private final long id;
    protected double x, y;

    // Basic movement
    protected double speed = 1.0;
    protected double targetX, targetY;

    // Shared inventory for all entities
    protected final Inventory inventory = new Inventory();

    // History of past positions for rendering
    private final List<Point2D> path = new ArrayList<>();

    /**
     * Construct at given coordinates and record starting position.
     */
    public Entity(double x, double y) {
        this.id = nextId++;
        this.x = x;
        this.y = y;
        path.add(new Point2D(x, y));
    }

    /** Unique identifier. */
    public long getId() { return id; }

    /** Current X coordinate. */
    public double getX() { return x; }

    /** Current Y coordinate. */
    public double getY() { return y; }

    /**
     * Teleport to new coordinates and record in history.
     */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
        path.add(new Point2D(x, y));
    }

    /** Access the entity's inventory. */
    public Inventory getInventory() { return inventory; }

    /**
     * Command the entity to move toward (tx,ty).
     */
    public void moveTo(double tx, double ty) {
        this.targetX = tx;
        this.targetY = ty;
    }

    /** Configure movement speed per tick. */
    public void setSpeed(double speed) { this.speed = speed; }
    public double getSpeed()   { return speed; }

    /**
     * Apply one tick of default movement toward target and record new position.
     * Subclasses should call this within tick() to enable basic movement.
     */
    protected void applyMovement() {
        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.hypot(dx, dy);
        if (dist <= speed) {
            x = targetX;
            y = targetY;
        } else {
            x += speed * dx / dist;
            y += speed * dy / dist;
        }
        path.add(new Point2D(x, y));
    }

    /**
     * Render the history of traveled path.
     */
    public void renderPath(GraphicsContext gc) {
        if (path.size() < 2) return;
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineDashes(null);
        gc.beginPath();
        Point2D start = path.get(0);
        gc.moveTo(start.getX(), start.getY());
        for (int i = 1; i < path.size(); i++) {
            Point2D p = path.get(i);
            gc.lineTo(p.getX(), p.getY());
        }
        gc.stroke();
    }

    /**
     * Compute a simple straight-line future path from current pos to target,
     * sampled at each speed-interval tick.
     */
    public List<Point2D> computeFuturePath() {
        List<Point2D> future = new ArrayList<>();
        double fx = x, fy = y;
        double dx = targetX - fx;
        double dy = targetY - fy;
        double dist = Math.hypot(dx, dy);
        if (dist == 0) return future;
        int steps = (int) Math.ceil(dist / speed);
        double stepX = dx / steps;
        double stepY = dy / steps;
        for (int i = 1; i <= steps; i++) {
            future.add(new Point2D(fx + stepX * i, fy + stepY * i));
        }
        return future;
    }

    /**
     * Render the predicted future path as a dashed line.
     */
    public void renderFuturePath(GraphicsContext gc) {
        List<Point2D> future = computeFuturePath();
        if (future.size() < 2) return;
        gc.setStroke(Color.GRAY);
        gc.setLineDashes(5, 5);
        gc.beginPath();
        gc.moveTo(x, y);
        for (Point2D p : future) {
            gc.lineTo(p.getX(), p.getY());
        }
        gc.stroke();
        gc.setLineDashes(null);
    }

    /**
     * Per-tick update logic. Subclasses must implement behavior and may call
     * applyMovement() for default movement.
     */
    @Override
    public abstract void tick();

    /**
     * Renders this entity. Subclasses should override to implement specific rendering.
     */
    public abstract void render(GraphicsContext gc);

    /**
     * ITooltipProvider implementation:
     * Base implementation of isMouseOver for entities.
     * Default behavior assumes a square/rectangular shape.
     * Subclasses might override for different shapes.
     */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        // Convert screen coordinates to world coordinates
        double worldX = camera.screenToWorldX(mouseX);
        double worldY = camera.screenToWorldY(mouseY);

        // This is just a base implementation.
        // Subclasses should provide more specific bounds checking.
        return false;
    }

    /**
     * ITooltipProvider implementation:
     * Create a tooltip with entity information.
     * Subclasses should override to provide specific tooltip content.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        // Create a basic tooltip with entity ID
        return new Tooltip(mouseX + 10, mouseY)
                .addLine("Entity #" + id);
    }
}