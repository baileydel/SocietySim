package com.example.societysim.tasks;

import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.world.Area;
import com.example.societysim.world.BoundingBox;

/**
 * A Task that must be carried out inside a particular Area.
 * Updated to work with any Entity type, not just Villager.
 * Now uses Area instead of Building for more flexible location requirements.
 */
public abstract class LocationalTask extends Task {
    private final Area requiredAt;

    /**
     * @param name       human‐readable name of task
     * @param duration   ticks required
     * @param requiredAt the Area where this task runs (must be non‐null)
     */
    public LocationalTask(String name, int duration, Area requiredAt) {
        super(name, duration);
        if (requiredAt == null) {
            throw new IllegalArgumentException("LocationalTask requires a non‐null Area");
        }
        this.requiredAt = requiredAt;
    }

    @Override
    public boolean hasRequiredLocation() {
        return this.requiredAt != null;
    }

    @Override
    public boolean isAtRequiredLocation(Entity entity) {
        // Check if entity's bounding box intersects with the area's bounding box
        return entity.getBoundingBox().intersects(requiredAt.getBoundingBox());
    }

    @Override
    public void perform(Entity entity) {
        // Only perform the task if at the required location
        if (isAtRequiredLocation(entity)) {
            super.perform(entity);
        }
        // Note: Movement is handled by the Brain/Villager system based on task location requirements
        // The entity will automatically move toward the required location when this task is active
    }

    /**
     * Gets the area where this task must be performed.
     *
     * @return the required area
     */
    public Area getRequiredArea() {
        return requiredAt;
    }

    /**
     * Gets the building where this task must be performed.
     * @deprecated Use getRequiredArea() instead for more flexible area types
     * @return the required area (may not be a Building)
     */
    @Deprecated
    public Area getRequiredBuilding() {
        return requiredAt;
    }
}