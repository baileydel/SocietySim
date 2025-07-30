package com.example.societysim.ai;

import com.example.societysim.entity.Entity;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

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
    
    // Task commitment tracking
    private long taskStartTime = 0;
    private static final long MIN_TASK_COMMITMENT_TIME = 2000; // 2 seconds minimum commitment
    private static final int PRIORITY_SWITCH_THRESHOLD = 3; // Minimum priority difference to switch tasks
    private boolean hasReachedTaskLocation = false;
    private int taskSwitchCount = 0; // Track excessive switching to increase commitment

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

            // For very high priority tasks (emergency situations), check immediately
            if (priority >= 50) { // Emergency threshold
                TaskEntry emergencyTask = new TaskEntry(task, priority);
                if (shouldSwitchToTask(emergencyTask)) {
                    System.out.println("Emergency task detected: " + task + " (priority " + priority + ")");
                    // Force immediate evaluation on next update
                    taskGenerationCooldown = 10; // Reset cooldown to trigger immediate check
                }
            }
        }
    }

    /**
     * Updates the brain, managing task execution and generation.
     * Should be called each tick.
     */
    public void update() {
        taskGenerationCooldown++;
        // Generate tasks every 10 ticks (0.5 seconds) for more responsive AI
        // but the commitment logic will prevent excessive switching
        if (taskGenerationCooldown % 10 == 0) {
            generateTasks();
        }

        // Check for higher priority tasks in the queue with commitment logic
        TaskEntry nextTaskEntry = peekNextTask();
        if (nextTaskEntry != null && shouldSwitchToTask(nextTaskEntry)) {
            System.out.println("Switching to task: " + nextTaskEntry.getTask() + ", priority: " + nextTaskEntry.getPriority());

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
                
                // Track task commitment
                taskStartTime = System.currentTimeMillis();
                hasReachedTaskLocation = false;
                System.out.println("Started new task: " + currentTask + " at time: " + taskStartTime);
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
                resetTaskCommitment();
            }
            else {
                if (currentTask != null) {
                    if (currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(entity)) {
                        // If the task requires a location and we're not there, skip this tick
                        return;
                    } else if (currentTask.hasRequiredLocation() && !hasReachedTaskLocation) {
                        // Mark that we've reached the task location
                        hasReachedTaskLocation = true;
                        System.out.println("Reached task location for: " + currentTask);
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
                        resetTaskCommitment();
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
            System.out.println("Interrupting task: " + currentTask);
            hashSet.remove(currentTask.hashCode());

            currentTask.interrupt();
            currentTask = null;
            currentTaskPriority = 0;
            resetTaskCommitment();
        }
    }
    
    /**
     * Resets task commitment tracking when a task ends.
     */
    private void resetTaskCommitment() {
        taskStartTime = 0;
        hasReachedTaskLocation = false;
        // Decay task switch count when tasks complete successfully (gradual forgiveness)
        if (taskSwitchCount > 0) {
            taskSwitchCount = Math.max(0, taskSwitchCount - 1);
            System.out.println("Task completed successfully, reducing switch count to: " + taskSwitchCount);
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
     * Determines whether the brain should switch to a new task based on commitment logic.
     * 
     * @param nextTaskEntry the potential new task to switch to
     * @return true if the brain should switch to the new task
     */
    private boolean shouldSwitchToTask(TaskEntry nextTaskEntry) {
        // If no current task, always switch
        if (currentTask == null) {
            return true;
        }
        
        int newTaskPriority = nextTaskEntry.getPriority();
        long currentTime = System.currentTimeMillis();
        long timeOnTask = currentTime - taskStartTime;
        
        // Calculate task progress (0.0 to 1.0)
        double taskProgress = currentTask.getProgressFraction();
        
        // Adaptive commitment based on recent switching behavior
        int adaptiveThreshold = PRIORITY_SWITCH_THRESHOLD + Math.min(taskSwitchCount, 10);
        long adaptiveCommitmentTime = MIN_TASK_COMMITMENT_TIME + (taskSwitchCount * 500L); // Increase commitment with switching
        
        // Don't switch if we haven't met minimum commitment time, unless it's much higher priority
        if (timeOnTask < adaptiveCommitmentTime) {
            int priorityDifference = newTaskPriority - currentTaskPriority;
            if (priorityDifference < adaptiveThreshold * 2) { // Require double threshold during commitment time
                System.out.println("Task commitment: staying with " + currentTask + " (time on task: " + timeOnTask + "ms, switches: " + taskSwitchCount + ")");
                return false;
            }
        }
        
        // If we've reached the task location, be more committed to finishing it
        if (hasReachedTaskLocation) {
            int priorityDifference = newTaskPriority - currentTaskPriority;
            // Require higher priority difference when at location
            if (priorityDifference < PRIORITY_SWITCH_THRESHOLD + 3) {
                System.out.println("Location commitment: staying with " + currentTask + " (at location, priority diff: " + priorityDifference + ")");
                return false;
            }
        }
        
        // If task is nearly complete (>75%), don't switch unless much higher priority
        if (taskProgress > 0.75) {
            int priorityDifference = newTaskPriority - currentTaskPriority;
            if (priorityDifference < PRIORITY_SWITCH_THRESHOLD * 3) { // Require triple threshold for near-complete tasks
                System.out.println("Progress commitment: staying with " + currentTask + " (progress: " + (taskProgress * 100) + "%)");
                return false;
            }
        }
        
        // Standard priority check with adaptive threshold
        if (newTaskPriority > currentTaskPriority + adaptiveThreshold) {
            System.out.println("Switching tasks: " + currentTask + " (priority " + currentTaskPriority + ") -> " + 
                             nextTaskEntry.getTask() + " (priority " + newTaskPriority + ") [threshold: " + adaptiveThreshold + "]");
            taskSwitchCount++; // Track task switching
            return true;
        }
        
        return false;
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
