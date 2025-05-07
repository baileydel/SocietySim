package com.example.societysim.tasks;

import com.example.societysim.entity.Entity;

/**
 * A task that makes an entity move to a specific location.
 * This is a simple movement task that demonstrates the basic task system.
 * It's designed to be highly interruptible by other tasks.
 */
public class WanderTask extends Task {
    private final float targetX;
    private final float targetY;
    private boolean isMoving = false;
    private boolean hasReachedTarget = false;

    /**
     * Creates a new wandering task.
     *
     * @param name the task name
     * @param targetX the x-coordinate of the destination
     * @param targetY the y-coordinate of the destination
     */
    public WanderTask(String name, float targetX, float targetY) {
        // Use a moderate duration - the task will complete when target is reached
        super(name, 600); // 30 seconds at 20 TPS
        this.targetX = targetX;
        this.targetY = targetY;
    }

    /**
     * Creates a new wandering task with specified name and coordinates.
     *
     * @param name the task name
     * @param targetX the x-coordinate of the destination
     * @param targetY the y-coordinate of the destination
     * @param duration the duration in ticks
     */
    public WanderTask(String name, float targetX, float targetY, int duration) {
        super(name, duration);
        this.targetX = targetX;
        this.targetY = targetY;
    }

    @Override
    public void perform(Entity entity) {
        if (hasReachedTarget) {
            return;
        }

        // Calculate distance to target
        float dx = targetX - entity.getX();
        float dy = targetY - entity.getY();
        float distance = (float) Math.hypot(dx, dy);

        // Check if we've reached the target
        if (distance <= entity.getSpeed()) {
            entity.setPosition(targetX, targetY);
            hasReachedTarget = true;
            return;
        }

        // Move toward target - works with any entity
        if (!isMoving) {
            entity.moveTo(targetX, targetY);
            isMoving = true;
        }

        // Apply the movement - Entity base class has this method
        entity.applyMovement();
    }

    @Override
    public boolean isComplete() {
        return hasReachedTarget;
    }

    @Override
    public boolean canPerform(Entity entity) {
        // All entities should be able to wander
        return true;
    }

    /**
     * This task is highly interruptible by design.
     * Overriding this method to clear the flag so it can be restarted cleanly.
     */
    @Override
    public void interrupt() {
        isMoving = false;
        super.interrupt();
    }

    /**
     * Gets the target x-coordinate.
     *
     * @return the target x-coordinate
     */
    public float getTargetX() {
        return targetX;
    }

    /**
     * Gets the target y-coordinate.
     *
     * @return the target y-coordinate
     */
    public float getTargetY() {
        return targetY;
    }
}