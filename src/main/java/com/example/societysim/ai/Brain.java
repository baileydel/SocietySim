package com.example.societysim.ai;

import com.example.societysim.entity.Entity;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;
import com.example.societysim.tasks.WanderTask;

import java.util.*;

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

    private final Set<Integer> hashSet = new HashSet<>();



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
        int hash = task.hashCode();

        if (!hashSet.contains(hash)) {
            hashSet.add(hash);

            taskQueue.add(new TaskEntry(task, priority));

            // If the new task has higher priority than the current task, interrupt the current task
            if (currentTask != null && priority > currentTaskPriority) {
                interruptCurrentTask();
            }
        }
    }

    /**
     * Updates the brain, managing task execution and generation.
     * Should be called each tick.
     */
    public void update() {
        taskGenerationCooldown++;
        if (taskGenerationCooldown % 20 == 0) {
            generateTasks();
        }

        // Check for higher priority tasks in the queue
        TaskEntry nextTaskEntry = peekNextTask();
        if (nextTaskEntry != null && (currentTask == null || nextTaskEntry.getPriority() > currentTaskPriority)) {
            System.out.println("nextTaskEntry: " + nextTaskEntry.getTask() + ", priority: " + nextTaskEntry.getPriority());


            // If we have a current task, interrupt it for the higher priority task
            if (currentTask != null) {
                hashSet.remove(currentTask.hashCode());
                interruptCurrentTask();
                System.out.println("Interrupting current task for higher priority task: " + nextTaskEntry.getTask());
            }

            // Get the next task
            TaskEntry entry = taskQueue.poll();
            Task nextTask = entry.getTask();

            // Assign the new task
            if (nextTask.canPerform(entity)) {
                currentTask = nextTask;
                currentTaskPriority = entry.getPriority();
                currentTask.setAssignedEntity(entity);
            }
        }

        // Process current task
        if (currentTask != null) {
            // Check if task is complete or invalid
            if (currentTask.isComplete()) {
                System.out.println("Current task complete: " + currentTask);
                hashSet.remove(currentTask.hashCode());

                currentTask = null;
                currentTaskPriority = 0;
            }
            else {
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
                    }
                    else {
                        System.out.println("Current task complete: " + currentTask);
                        hashSet.remove(currentTask.hashCode());

                        currentTask = null;
                        currentTaskPriority = 0;
                    }
                }
            }
        }
    }


    /**
     * Interrupts the current task.
     */
    private void interruptCurrentTask() {
        if (currentTask != null) {
            System.out.println("Current task complete: " + currentTask);
            hashSet.remove(currentTask.hashCode());

            currentTask.interrupt();
            currentTask = null;
            currentTaskPriority = 0;

        }
    }

    /**
     * Interrupts the current task and clears the task queue.
     */
    public void clearTasks() {
        interruptCurrentTask();
        hashSet.clear();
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
     * Generates new tasks from behaviors, but filters out duplicates.
     */
    private void generateTasks() {
        for (Behavior behavior : behaviors) {
            if (!behavior.shouldExecute(entity)) continue;

            for (TaskWithPriority twp : behavior.getTasks(entity)) {
                Task t = twp.task;
                if (t.canPerform(entity)) {
                    addTask(t, twp.priority);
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
     * Returns a copy of the task queue for display purposes.
     * This is used by the UI to visualize the task prioritization.
     *
     * @return a list of task entries in the queue, ordered by priority
     */
    public List<TaskEntry> getTaskQueueForDisplay() {
        // Create a list to hold the task entries
        List<TaskEntry> displayList = new ArrayList<>();

        // Create a copy of the queue so we don't modify the actual queue
        PriorityQueue<TaskEntry> queueCopy = new PriorityQueue<>(taskQueue);

        // Extract tasks in priority order
        while (!queueCopy.isEmpty()) {
            displayList.add(queueCopy.poll());
        }

        return displayList;
    }

    public void onTaskCompleted(Task task) {
        System.out.println("Current task complete: " + currentTask);
        hashSet.remove(task.hashCode());
    }

    /**
     * Helper class to store task entries with priorities.
     */
    public static class TaskEntry {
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