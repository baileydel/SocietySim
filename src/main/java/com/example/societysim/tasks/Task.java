package com.example.societysim.tasks;

import com.example.societysim.entity.Villager;

/**
 * Base class for any time‐based, interruptible action.
 */
public abstract class Task {
    private final String name;
    private final int duration;     // total ticks required
    protected int progress = 0;       // ticks completed

    /**
     * Creates a task that can be done anywhere.
     */
    public Task(String name, int duration) {
        this.name = name;
        this.duration = duration;
    }

    /** Advance the task by one tick. */
    public void tick() {
        if (progress < duration) progress++;
    }

    /** Has the task reached its end? */
    public boolean isComplete() {
        return progress >= duration;
    }

    /** 0.0–1.0 progress fraction for rendering. */
    public double getProgressFraction() {
        return (double) progress / duration;
    }

    /** Human‐readable name of this task. */
    public String getName() {
        return name;
    }

    /** Interrupting loses all progress. */
    public void interrupt() {
        progress = 0;
    }

    /**
     * By default, plain Tasks have no location requirement.
     */
    public boolean hasRequiredLocation() {
        return false;
    }

    /**
     * Always true when no location is required.
     */
    public boolean isAtRequiredLocation(Villager actor) {
        return true;
    }
}
