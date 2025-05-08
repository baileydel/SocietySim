package com.example.societysim.tasks;

import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import java.util.Objects; // ← added import

/**
 * Base class for any time‐based, interruptible action.
 * Updated to work with any Entity type, not just Villager.
 */
public abstract class Task {
    private final String name;
    private int duration;
    protected int progress = 0;
    private Entity assignedEntity;

    /**
     * Creates a task that can be done anywhere.
     *
     * @param name the task name
     * @param duration the task duration in ticks
     */
    public Task(String name, int duration) {
        this.name = name;
        this.duration = duration;
    }

    /**
     * Performs one tick of this task for the assigned entity.
     * This is the main method that subclasses should override to implement
     * task-specific behavior.
     *
     * @param entity the entity performing the task
     */
    public void perform(Entity entity) {
        if (progress < duration) {
            progress++;

            // Check if task just completed
            if (isComplete() && assignedEntity != null) {
                onComplete();
            }
        }
    }

    /**
     * Checks if this task can be performed by the given entity.
     * Override this method to implement task-specific preconditions.
     *
     * @param entity the entity to check
     * @return true if the entity can perform this task
     */
    public boolean canPerform(Entity entity) {
        return true; // Default implementation allows any entity
    }

    /**
     * Called when the task is completed.
     * This notifies the entity's job or brain about task completion.
     */
    protected void onComplete() {
        // For backward compatibility with villager job system
        if (assignedEntity instanceof Villager) {
            Villager villager = (Villager) assignedEntity;
            if (villager.getCurrentJob() != null) {
                villager.getCurrentJob().onTaskCompleted(this);
                villager.getBrain().onTaskCompleted(this);
            }
        }
    }

    /** Advance the task by one tick. */
    public void tick() {
        if (assignedEntity != null) {
            perform(assignedEntity);
        } else {
            // Legacy behavior when no entity is assigned
            if (progress < duration) {
                progress++;
            }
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
     * Override this in location-specific tasks.
     *
     * @param entity the entity to check location for
     * @return true if the entity is at the required location
     */
    public boolean isAtRequiredLocation(Entity entity) {
        return true;
    }

    /**
     * Backward compatibility method for existing code that uses Villager.
     *
     * @param villager the villager to check location for
     * @return true if the villager is at the required location
     */
    public boolean isAtRequiredLocation(Villager villager) {
        return isAtRequiredLocation((Entity) villager);
    }

    /**
     * Sets the entity assigned to this task.
     *
     * @param entity the entity who will perform this task
     */
    public void setAssignedEntity(Entity entity) {
        this.assignedEntity = entity;
    }

    /**
     * Gets the entity assigned to this task.
     *
     * @return the assigned entity, or null if none
     */
    public Entity getAssignedEntity() {
        return assignedEntity;
    }

    /**
     * Legacy method for backward compatibility.
     *
     * @param villager the villager to assign
     */
    public void setAssignedVillager(Villager villager) {
        setAssignedEntity(villager);
    }

    /**
     * Legacy method for backward compatibility.
     *
     * @return the assigned villager, or null if none or if assigned entity is not a villager
     */
    public Villager getAssignedVillager() {
        if (assignedEntity instanceof Villager) {
            return (Villager) assignedEntity;
        }
        return null;
    }

    // ────────────────────────────────────────────────────────────────────────────
    // Added hashCode() so Task instances can be used in hash-based collections.
    @Override
    public int hashCode() {
        return Objects.hash(getClass(), name, duration, progress);
    }
}
