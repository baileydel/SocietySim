package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.entity.Villager;

/**
 * A Task that must be carried out inside a particular Building.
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
    public boolean isAtRequiredLocation(Villager actor) {
        double x = actor.getX(), y = actor.getY();
        return x >= requiredAt.getX()
                && x <= requiredAt.getX() + requiredAt.getWidth()
                && y >= requiredAt.getY()
                && y <= requiredAt.getY() + requiredAt.getHeight();
    }
}
