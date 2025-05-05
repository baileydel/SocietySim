package com.example.societysim.ai;

import com.example.societysim.entity.Entity;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.List;

/**
 * Represents a behavior pattern that can generate tasks for an entity.
 * Behaviors are the decision-making components that determine what tasks
 * an entity should perform based on the current state of the entity and world.
 */
public interface Behavior {
    /**
     * Determines if this behavior should be executed for the entity.
     *
     * @param entity the entity to check
     * @return true if this behavior should generate tasks
     */
    boolean shouldExecute(Entity entity);
    
    /**
     * Generates tasks for the entity with associated priorities.
     *
     * @param entity the entity to generate tasks for
     * @return a list of tasks with priorities
     */
    List<TaskWithPriority> getTasks(Entity entity);
    
    /**
     * Gets the name of this behavior for debugging and UI purposes.
     *
     * @return the behavior name
     */
    String getName();
}