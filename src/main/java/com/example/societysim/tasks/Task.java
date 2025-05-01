package com.example.societysim.tasks;

import com.example.societysim.entity.Villager;

/**
 * Base class for any time‐based, interruptible action.
 */
public abstract class Task {
    private final String name;
    private int duration;     // total ticks required
    protected int progress = 0;       // ticks completed
    private Villager assignedVillager; // Reference to the villager performing this task

    /**
     * Creates a task that can be done anywhere.
     */
    public Task(String name, int duration) {
        this.name = name;
        this.duration = duration;
    }

    /** Advance the task by one tick. */
    public void tick() {
        if (progress < duration) {
            progress++;

            // Check if task just completed
            if (isComplete() && assignedVillager != null) {
                onComplete();
            }
        }
    }

    /**
     * Called when the task is completed.
     * This notifies the villager's job about task completion.
     */
    protected void onComplete() {
        if (assignedVillager != null && assignedVillager.getCurrentJob() != null) {
            assignedVillager.getCurrentJob().onTaskCompleted(this);
        }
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

    /** Get the task duration in ticks. */
    public int getDuration() {
        return duration;
    }

    /** Modify the task duration (for job-based bonuses). */
    public void setDuration(int duration) {
        if (duration < 1) duration = 1;
        this.duration = duration;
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

    /**
     * Sets the villager assigned to this task.
     *
     * @param villager the villager who will perform this task
     */
    public void setAssignedVillager(Villager villager) {
        this.assignedVillager = villager;
    }

    /**
     * Gets the villager assigned to this task.
     *
     * @return the assigned villager, or null if none
     */
    public Villager getAssignedVillager() {
        return assignedVillager;
    }
}