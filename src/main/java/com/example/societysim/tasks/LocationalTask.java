package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

/**
 * A Task that must be carried out inside a particular Building.
 * Updated to work with any Entity type, not just Villager.
 */
public abstract class LocationalTask extends Task {
    private final Building requiredAt;

    /**
     * @param name       human‐readable name of task
     * @param duration   ticks required
     * @param requiredAt the Building where this task runs (must be non‐null)
     */
    public LocationalTask(String name, int duration, Building requiredAt) {
        super(name, duration);
        if (requiredAt == null) {
            throw new IllegalArgumentException("LocationalTask requires a non‐null Building");
        }
        this.requiredAt = requiredAt;
    }

    @Override
    public boolean hasRequiredLocation() {
        return true;
    }

    @Override
    public boolean isAtRequiredLocation(Entity entity) {
        double x = entity.getX(), y = entity.getY();
        return x >= requiredAt.getX()
                && x <= requiredAt.getX() + requiredAt.getWidth()
                && y >= requiredAt.getY()
                && y <= requiredAt.getY() + requiredAt.getHeight();
    }

    @Override
    public void perform(Entity entity) {
        // Only perform the task if at the required location
        if (isAtRequiredLocation(entity)) {
            super.perform(entity);
        } else {
            // If entity has movement capabilities, try to move toward the required location
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                // Move toward the center of the building
                double targetX = requiredAt.getX() + requiredAt.getWidth() / 2;
                double targetY = requiredAt.getY() + requiredAt.getHeight() / 2;
                villager.moveTo(targetX, targetY);

                // IMPORTANT FIX: Apply movement immediately to avoid getting stuck
                villager.applyMovement();
            }
        }
    }

    /**
     * Gets the building where this task must be performed.
     *
     * @return the required building
     */
    public Building getRequiredBuilding() {
        return requiredAt;
    }
}