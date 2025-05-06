package com.example.societysim.ai;

import com.example.societysim.entity.Entity;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;
import com.example.societysim.tasks.WanderTask;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Comparator;

/**
 * Represents the AI "brain" of an entity, managing its tasks and behaviors.
 * The brain schedules tasks based on priority and provides the main decision-making
 * process for the entity.
 */
public class Brain {
    // The entity this brain controls
    private final Entity entity;

    // Task queue ordered by priority
    private final PriorityQueue<TaskEntry> taskQueue;

    // Available behaviors that can generate tasks
    private final List<Behavior> behaviors = new ArrayList<>();

    // Currently executing task
    private Task currentTask = null;

    // Track the priority of the current task
    private int currentTaskPriority = 0;

    // Cooldown counter for task generation
    private int taskGenerationCooldown = 0;
    // Task generation interval
    private static final int TASK_GENERATION_INTERVAL = 5; // Generate tasks more frequently

    // Counter to track how long an entity has been stuck going to a location
    private int stuckAtLocationCounter = 0;
    private static final int MAX_STUCK_TIME = 100; // If stuck for this many ticks, try a different task

    /**
     * Creates a new brain for the specified entity.
     *
     * @param entity the entity this brain controls
     */
    public Brain(Entity entity) {
        this.entity = entity;
        this.taskQueue = new PriorityQueue<>(Comparator.comparingInt(TaskEntry::getPriority).reversed());
    }

    /**
     * Adds a behavior to this brain.
     *
     * @param behavior the behavior to add
     */
    public void addBehavior(Behavior behavior) {
        behaviors.add(behavior);
    }

    /**
     * Adds a task to the queue with the specified priority.
     * Higher priority tasks will be executed first.
     *
     * @param task the task to add
     * @param priority the task priority (higher values = higher priority)
     */
    public void addTask(Task task, int priority) {
        taskQueue.add(new TaskEntry(task, priority));

        // If the new task has higher priority than the current task, interrupt the current task
        if (currentTask != null && priority > currentTaskPriority) {
            interruptCurrentTask();
        }
    }

    /**
     * Updates the brain, managing task execution and generation.
     * Should be called each tick.
     */
    public void update() {
        // Process current task
        if (currentTask != null) {
            // Check if task is complete or invalid
            if (currentTask.isComplete()) {
                currentTask = null;
                currentTaskPriority = 0;
                stuckAtLocationCounter = 0;
            }
            else {
                // Handle location-based tasks and potential stuck detection
                if (currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(entity)) {
                    stuckAtLocationCounter++;

                    // If we've been trying to reach the location for too long, consider ourselves stuck
                    if (stuckAtLocationCounter > MAX_STUCK_TIME) {
                        System.out.println("Entity appears to be stuck going to location. Trying a different task.");
                        interruptCurrentTask();
                    }
                }
                else {
                    // We're either at the location or the task doesn't require a location
                    stuckAtLocationCounter = 0;
                }

                if (currentTask != null) {
                    if (currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(entity)) {
                        // If the task requires a location and we're not there, skip this tick
                        return;
                    }

                    // Perform the task
                    currentTask.perform(entity);

                    // If still not complete, continue with this task
                    if (!currentTask.isComplete()) {
                        return;
                    } else {
                        currentTask = null;
                        currentTaskPriority = 0;
                        stuckAtLocationCounter = 0;
                    }
                }
            }
        }

        // Check for higher priority tasks in the queue
        TaskEntry nextTaskEntry = peekNextTask();
        if (nextTaskEntry != null &&
                (currentTask == null || nextTaskEntry.getPriority() > currentTaskPriority)) {

            // If we have a current task, interrupt it for the higher priority task
            if (currentTask != null) {
                interruptCurrentTask();
            }

            // Get the next task
            TaskEntry entry = taskQueue.poll();
            Task nextTask = entry.getTask();

            // Assign the new task
            if (nextTask.canPerform(entity)) {
                currentTask = nextTask;
                currentTaskPriority = entry.getPriority();
                currentTask.setAssignedEntity(entity);
                stuckAtLocationCounter = 0;
            }
        } else if (currentTask == null) {
            // Find a new task if needed
            currentTask = getNextTask();
            if (currentTask != null) {
                stuckAtLocationCounter = 0;
            }
        }

        // Generate new tasks if it's time
        taskGenerationCooldown--;
        if (taskGenerationCooldown <= 0) {
            generateTasks();
            taskGenerationCooldown = TASK_GENERATION_INTERVAL;
        }
    }

    /**
     * Interrupts the current task.
     */
    private void interruptCurrentTask() {
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
            currentTaskPriority = 0;
            stuckAtLocationCounter = 0;
        }
    }

    /**
     * Interrupts the current task and clears the task queue.
     */
    public void clearTasks() {
        interruptCurrentTask();
        taskQueue.clear();
    }

    /**
     * Peeks at the next task in the queue without removing it.
     *
     * @return the next task entry, or null if none are available
     */
    private TaskEntry peekNextTask() {
        return taskQueue.peek();
    }

    /**
     * Gets the next task from the queue.
     *
     * @return the next task, or null if none are available
     */
    private Task getNextTask() {
        while (!taskQueue.isEmpty()) {
            TaskEntry entry = taskQueue.poll();
            Task task = entry.getTask();

            // Check if task is still valid
            if (task.canPerform(entity)) {
                task.setAssignedEntity(entity);
                currentTaskPriority = entry.getPriority();
                return task;
            }
        }

        return null;
    }

    /**
     * Generates new tasks from behaviors.
     * Each behavior can suggest tasks to add to the queue.
     */
    private void generateTasks() {
        for (Behavior behavior : behaviors) {
            if (behavior.shouldExecute(entity)) {
                List<TaskWithPriority> tasks = behavior.getTasks(entity);

                for (TaskWithPriority twp : tasks) {
                    addTask(twp.task, twp.priority);
                }
            }
        }
    }

    /**
     * Gets the entity controlled by this brain.
     *
     * @return the entity
     */
    public Entity getEntity() {
        return entity;
    }

    /**
     * Gets the currently executing task.
     *
     * @return the current task, or null if none
     */
    public Task getCurrentTask() {
        return currentTask;
    }

    /**
     * Gets the priority of the current task.
     *
     * @return the current task priority, or 0 if no task
     */
    public int getCurrentTaskPriority() {
        return currentTaskPriority;
    }

    /**
     * Checks if the current task is a wandering task.
     *
     * @return true if the current task is a wandering task
     */
    public boolean isCurrentTaskWandering() {
        return currentTask instanceof WanderTask;
    }

    /**
     * Helper class to store task entries with priorities.
     */
    private static class TaskEntry {
        private final Task task;
        private final int priority;

        public TaskEntry(Task task, int priority) {
            this.task = task;
            this.priority = priority;
        }

        public Task getTask() {
            return task;
        }

        public int getPriority() {
            return priority;
        }
    }
}