package com.example.societysim.tasks;

import com.example.societysim.tasks.Task;

/**
 * A simple container class that pairs a task with its priority.
 * Used by behaviors to return tasks with associated priorities.
 */
public class TaskWithPriority {
    public final Task task;
    public final int priority;
    
    /**
     * Creates a new task with priority pairing.
     *
     * @param task the task
     * @param priority the priority (higher numbers = higher priority)
     */
    public TaskWithPriority(Task task, int priority) {
        this.task = task;
        this.priority = priority;
    }
}