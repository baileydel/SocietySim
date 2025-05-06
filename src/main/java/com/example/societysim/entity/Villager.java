package com.example.societysim.entity;


import com.example.societysim.ai.Behavior;
import com.example.societysim.tasks.WanderTask;
import com.example.societysim.world.CalendarSystem;
import com.example.societysim.items.IPlantable;
import com.example.societysim.items.Item;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.job.Job;
import com.example.societysim.rendering.TextRenderer;
import com.example.societysim.ai.Brain;
import com.example.societysim.tasks.HarvestTask;
import com.example.societysim.tasks.PlantTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Villager entity: represents a person in the simulation.
 * Handles movement, tasks, jobs, and stats tracking.
 * Updated to use Brain for AI decision making and to render its own info panel.
 */
public class Villager extends Entity {
    // Random number generator for movement
    private final Random random = new Random();

    // Physical properties
    private final float size;

    // Home village & role
    private final Village home;


    // Job and task management (legacy support)
    private Job currentJob;
    private Task currentTask;

    // Stats tracking
    private boolean alive = true;
    private int age = 0;
    private double health = 100;
    private double hunger = 0;
    private double happiness = 100;

    // Rendering properties
    private Vector4f progressBarBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f); // Gray
    private Vector4f progressBarFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f); // Green

    private static final Vector4f STAT_GOOD_COLOR = new Vector4f(0.0f, 0.8f, 0.0f, 1.0f);
    private static final Vector4f STAT_WARNING_COLOR = new Vector4f(0.8f, 0.8f, 0.0f, 1.0f);
    private static final Vector4f STAT_DANGER_COLOR = new Vector4f(0.8f, 0.0f, 0.0f, 1.0f);

    /**
     * Creates a new villager in the specified village.
     *
     * @param home the home village
     * @param size the visual size of the villager
     */
    public Villager(Village home, double size) {
        super(0, 0);

        this.home = home;
        this.size = (float) size;
        this.currentTask = null;

        // Start at a random position within the village
        randomizePosition();

        // Set default movement speed
        setSpeed(1.2f);

        // Set default appearance based on role
        updateAppearance();
    }

    /**
     * Places the villager at a random position within their home village.
     */
    private void randomizePosition() {
        float startX = home.getX() + random.nextFloat() * home.getSize();
        float startY = home.getY() + random.nextFloat() * home.getSize();
        setPosition(startX, startY);
        pickNewTarget();
    }

    /**
     * Selects a new random movement target, potentially outside the village.
     */
    private void pickNewTarget() {
        // Choose whether to stay near village or wander further
        if (random.nextFloat() < 0.7f) {
            // 70% chance to stay relatively close to village
            float explorationRadius = home.getSize() * 2;

            float centerX = home.getX() + home.getSize() / 2;
            float centerY = home.getY() + home.getSize() / 2;

            // Random angle and distance within radius
            float angle = random.nextFloat() * (float)Math.PI * 2;
            float distance = random.nextFloat() * explorationRadius;

            float tx = centerX + (float)Math.cos(angle) * distance;
            float ty = centerY + (float)Math.sin(angle) * distance;

            moveTo(tx, ty);
        } else {
            // 30% chance to explore further away - now unlimited
            float randomDistance = 500 + random.nextFloat() * 500; // Between 500 and 1000 units
            float angle = random.nextFloat() * (float)Math.PI * 2;

            float tx = home.getX() + (float)Math.cos(angle) * randomDistance;
            float ty = home.getY() + (float)Math.sin(angle) * randomDistance;

            moveTo(tx, ty);
        }
    }

    @Override
    public void tick() {
        if (!alive) return;

        // Age the villager
        age++;

        // Update appearance based on state
        updateAppearance();

        // Important: Update the brain FIRST - this is our primary task source
        if (brain != null) {
            brain.update();
        }

        // Get the current task from the brain (if any)
        Task brainTask = brain != null ? brain.getCurrentTask() : null;

        // Handle movement for brain tasks that require location
        if (brainTask != null && brainTask.hasRequiredLocation() && !brainTask.isAtRequiredLocation(this)) {
            // We need to move to the required location
            applyMovement();
        }
        // Handle legacy tasks (for backward compatibility)
        else if (brainTask == null && currentTask != null) {
            processLegacyTask();
        }
        // If no task is assigned at all, ensure movement continues
        else if (brainTask == null && currentTask == null) {
            // Continue movement to target if we're not there yet
            float distance = (float) Math.hypot(targetX - x, targetY - y);
            if (distance > 0.1f) {
                applyMovement();
            }
            // If we've reached our target and have no task, the brain will eventually
            // generate a new WanderTask through the WanderBehavior
        }

        // Process current job (legacy support)
        if (currentJob != null) {
            currentJob.tick();
        }

        // Get the calendar from the village
        CalendarSystem calendar = null;
        if (home != null && home.getGameWorld() != null) {
            calendar = home.getGameWorld().getCalendar();
        }

        // Update stats with time awareness if calendar is available
        if (calendar != null) {
            updateStats(calendar);
        } else {
            // Fall back to simpler stats update if no calendar
            updateBasicStats();
        }

        // Print task debug info every 100 ticks
        if (age % 100 == 0) {
            Task currentTaskToLog = brain.getCurrentTask();
            if (currentTaskToLog != null) {
                System.out.println(this + " Task: " + currentTaskToLog.getName() +
                        " - Progress: " + Math.round(currentTaskToLog.getProgressFraction() * 100) + "%" +
                        (currentTaskToLog.hasRequiredLocation() ?
                                " - At location: " + currentTaskToLog.isAtRequiredLocation(this) : ""));
            } else {
                System.out.println(this + " is idle, looking for tasks...");
            }
        }
    }

    /**
     * Processes the current legacy task, handling completion and requirements.
     * This is for backward compatibility with the original task system.
     */
    private void processLegacyTask() {
        if (currentTask == null) return;

        // Handle location-based tasks
        if (currentTask.hasRequiredLocation()) {
            // Only progress task if at required location
            if (currentTask.isAtRequiredLocation(this)) {
                currentTask.tick();
            } else {
                // Continue movement if not at the required location
                applyMovement();
            }
        } else {
            // Process regular task (no location requirement)
            currentTask.tick();
        }

        // Handle task completion
        if (currentTask != null && currentTask.isComplete()) {
            currentTask = null;

            // If no further task, pick a random destination
            pickNewTarget();
        }
    }

    /**
     * Processes the current task, handling completion and requirements.
     * This is legacy code, maintained for backward compatibility.
     */
    private void processTask() {
        // Handle location-based tasks
        if (currentTask.hasRequiredLocation()) {
            // Only progress task if at required location
            currentTask.tick();

            // Handle task completion
            if (currentTask.isComplete()) {
                currentTask = null;
                pickNewTarget();
                return;
            }

            // Continue movement if not at the required location
            if (!currentTask.isAtRequiredLocation(this)) {
                applyMovement();
            }
        } else {
            // Process regular task (no location requirement)
            currentTask.tick();

            // Handle task completion
            if (currentTask.isComplete()) {
                currentTask = null;
            }
        }
    }

    /**
     * Gets a detailed status of the villager's current activity.
     * This is useful for debugging when the villager appears to be idle.
     *
     * @return a string describing the villager's current activity status
     */
    public String getDetailedActivityStatus() {
        StringBuilder status = new StringBuilder();

        // Check brain's current task
        Task brainTask = brain.getCurrentTask();
        if (brainTask != null) {
            status.append("Brain task: ").append(brainTask.getName())
                    .append(" (").append(Math.round(brainTask.getProgressFraction() * 100)).append("%)");
        } else {
            status.append("Brain task: None");
        }

        // Check legacy current task
        if (currentTask != null) {
            status.append("\nLegacy task: ").append(currentTask.getName())
                    .append(" (").append(Math.round(currentTask.getProgressFraction() * 100)).append("%)");
        } else {
            status.append("\nLegacy task: None");
        }

        // Check current job
        if (currentJob != null) {
            status.append("\nJob: ").append(currentJob.getTitle())
                    .append(" (Level ").append(currentJob.getLevel()).append(")");
        } else {
            status.append("\nJob: None");
        }

        // Check movement status
        float dist = (float) Math.hypot(targetX - x, targetY - y);
        if (dist > 0.1f) {
            status.append("\nMoving: ").append(Math.round(dist)).append(" units to target");
        } else {
            status.append("\nMovement: Stationary");
        }

        // Add key stats
        status.append("\nHealth=").append(Math.round(health))
                .append(", Hunger=").append(Math.round(hunger))
                .append(", Happiness=").append(Math.round(happiness));

        return status.toString();
    }

    /**
     * Processes movement and destination arrival.
     */
    private void processMovement() {
        // Check if we've reached our destination
        float dx = targetX - x;
        float dy = targetY - y;
        float dist = (float) Math.hypot(dx, dy);

        if (dist < speed) {
            // Arrived at destination
            setPosition(targetX, targetY);

            // Look for a new task if we have a job
            if (currentJob != null) {
                List<Task> possibleTasks = currentJob.generatePossibleTasks();
                if (!possibleTasks.isEmpty()) {
                    assignTask(possibleTasks.get(0));
                    return;
                }
            }

            // No task assigned, pick a new random destination
            pickNewTarget();
        } else {
            // Continue moving toward target
            applyMovement();
        }
    }

    /**
     * Modifies the updateStats method to consider time of day and sleeping status.
     * This should replace or be integrated with the existing updateStats method.
     *
     * @param calendar the calendar system for time tracking
     */
    private void updateStats(CalendarSystem calendar) {
        // Increase hunger over time
        hunger = Math.min(100, hunger + 0.01);


        // Decrease happiness over time, increased when needs are not met
        double happinessDecayRate = 0.005;
        if (hunger > 70) happinessDecayRate *= 1.5; // Hungrier = less happy

        happiness = Math.max(0, happiness - happinessDecayRate);

        // Check for death conditions (not implemented)
        // For now, just set a minimum health value
        health = Math.max(30, health);
    }


    private void updateBasicStats() {
        // Increase hunger over time
        hunger = Math.min(100, hunger + 0.01);

        // Decrease happiness over time
        happiness = Math.max(0, happiness - 0.005);

        // Check for death conditions (not implemented)
        // For now, just set a minimum health value
        health = Math.max(30, health);
    }

    /**
     * Increases the villager's happiness by the specified amount.
     * Ensures happiness stays within the valid range (0-100).
     *
     * @param amount the amount to increase happiness by
     */
    public void increaseHappiness(double amount) {
        happiness = Math.min(100, happiness + amount);
    }

    /**
     * Decreases the villager's happiness by the specified amount.
     * Ensures happiness stays within the valid range (0-100).
     *
     * @param amount the amount to decrease happiness by
     */
    public void decreaseHappiness(double amount) {
        happiness = Math.max(0, happiness - amount);
    }

    /**
     * Checks if the villager is currently sleeping.
     *
     * @return true if the villager is performing a sleeping task
     */
    public boolean isSleeping() {
        if (currentTask != null && currentTask instanceof com.example.societysim.tasks.SleepingTask) {
            return true;
        }

        // Also check brain's current task
        if (brain != null && brain.getCurrentTask() instanceof com.example.societysim.tasks.SleepingTask) {
            return true;
        }

        return false;
    }

    /**
     * Updates the villager's appearance based on current state (sleeping, role, etc.)
     * This should replace or be integrated with the existing updateAppearance method.
     */
    public void updateAppearance() {
        // If sleeping, use a different color
        if (isSleeping()) {
            setColor(new Vector4f(0.5f, 0.5f, 0.7f, 1.0f)); // Blue-ish for sleeping
            return;
        }

        if (currentJob != null) {
            setColor(currentJob.getColor());
        }
        else {
            setColor(new Vector4f(0.956f, 0.643f, 0.376f, 1.0f)); // Sandy brown
        }
    }

    // These methods would be integrated into the Villager class

    /**
     * Interrupts the current task if any.
     * This now correctly handles both brain tasks and legacy tasks.
     */
    public void interruptTask() {
        // Clear brain tasks first
        if (brain != null) {
            brain.clearTasks();
        }

        // Then handle legacy task
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
        }
    }

    /**
     * Assigns a new task to this villager, interrupting any current task.
     * This method is maintained for backward compatibility.
     *
     * @param task the task to assign
     * @param priority the priority of the task (higher values = higher priority)
     */
    public void assignTask(Task task, int priority) {
        if (brain != null) {
            // Use the brain's task system with the specified priority
            brain.addTask(task, priority);
        } else {
            // Legacy fallback
            assignTask(task);
        }
    }

    /**
     * Assigns a new task to this villager, interrupting any current task.
     * This method is maintained for backward compatibility.
     * Uses a default medium priority.
     *
     * @param task the task to assign
     */
    public void assignTask(Task task) {
        // Default to medium priority (50)
        assignTask(task, 50);
    }

    /**
     * Gets the current task from either the brain or legacy system.
     * Prioritizes brain tasks over legacy tasks.
     *
     * @return the current task, or null if none
     */
    public Task getTask() {
        // Check brain first
        if (brain != null) {
            Task brainTask = brain.getCurrentTask();
            if (brainTask != null) {
                return brainTask;
            }
        }

        // Fall back to legacy task
        return currentTask;
    }

    /**
     * Force the villager to wander to a specific location.
     * This is useful for UI interaction when the player clicks to move a villager.
     *
     * @param targetX the x-coordinate to wander to
     * @param targetY the y-coordinate to wander to
     */
    public void forceWander(float targetX, float targetY) {
        // Create a new wander task with high priority
        Task wanderTask = new WanderTask("Forced Wandering", targetX, targetY);

        // Assign it with high priority (70) to override most other tasks
        // but not critical tasks like sleeping (90) or harvesting (80)
        assignTask(wanderTask, 70);
    }

    /**
     * Sets the villager's job, updating their role to match.
     *
     * @param job the new job
     */
    public void setJob(Job job) {
        // Assign new job
        this.currentJob = job;

        if (job != null) {
            // Initialize job with this villager
            job.assignTo(this);


            for (Behavior b : job.getAllBehaviors()) {
                // Add each behavior to the villager's brain
                brain.addBehavior(b);
            }

            // Update appearance based on new role
            updateAppearance();
        }
    }

    /**
     * Checks if this villager is at the specified building.
     *
     * @param building the building to check
     * @return true if the villager is at the building
     */
    public boolean isAtBuilding(Building building) {
        return x >= building.getX() &&
                x <= building.getX() + building.getWidth() &&
                y >= building.getY() &&
                y <= building.getY() + building.getHeight();
    }

    /**
     * Creates a tooltip for this villager.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return a tooltip with villager information
     */
    /**
     * Creates a tooltip for this villager with enhanced status information.
     * Use this to replace the existing createTooltip method.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return a tooltip with villager information
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip((float) mouseX + 10, (float) mouseY);

        // Basic info
        tooltip.addLine("Villager");
        tooltip.addLine("Role: " + getRole());

        // Get current task (prioritizing brain task over legacy task)
        Task currentTask = brain.getCurrentTask();
        if (currentTask == null) {
            currentTask = this.currentTask;
        }

        if (currentTask != null) {
            tooltip.addLine("Task: " + currentTask.getName());
            tooltip.addLine(String.format("Progress: %.1f%%", currentTask.getProgressFraction() * 100));

            // Location task status
            if (currentTask.hasRequiredLocation()) {
                if (currentTask.isAtRequiredLocation(this)) {
                    tooltip.addLine("At required location");
                } else {
                    tooltip.addLine("Moving to required location");
                }
            }
        }
        else if (isSleeping()) {
            tooltip.addLine("Sleeping");
        }
        else {
            tooltip.addLine("Idle - Seeking task");
        }

        // Stats
        tooltip.addLine(String.format("Age: %.1f years", getAgeYears()));
        tooltip.addLine(String.format("Health: %.0f%%", health));
        tooltip.addLine(String.format("Hunger: %.0f%%", hunger));
        tooltip.addLine(String.format("Happiness: %.0f%%", happiness));

        // Add inventory info if not empty
        if (!inventory.getStacks().isEmpty()) {
            tooltip.addLine("Inventory:");
            inventory.getStacks().forEach(stack ->
                    tooltip.addLine("  " + stack.toString())
            );
        }

        return tooltip;
    }

    /**
     * Checks if a point is inside this villager.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the villager
     */
    @Override
    public boolean isInside(float worldX, float worldY) {
        // Calculate distance from center of villager circle
        float centerX = x + size / 2;
        float centerY = y + size / 2;
        float distance = (float) Math.hypot(worldX - centerX, worldY - centerY);

        // Is the point within the circle?
        return distance <= size / 2;
    }

    /**
     * Gets the vertices for rendering this villager as a quad.
     *
     * @return a list of 4 vertices (x, y coordinates)
     */
    @Override
    public List<Vector2f> getVertices() {
        List<Vector2f> vertices = new ArrayList<>();

        // Square vertices (counter-clockwise)
        vertices.add(new Vector2f(x, y));                 // Top-left
        vertices.add(new Vector2f(x + size, y));          // Top-right
        vertices.add(new Vector2f(x + size, y + size));   // Bottom-right
        vertices.add(new Vector2f(x, y + size));          // Bottom-left

        return vertices;
    }

    /**
     * Gets an appropriate color for a stat based on its value.
     *
     * @param value the stat value (0-100)
     * @return the color for the stat
     */
    private Vector4f getStatColor(double value) {
        if (value >= 70) {
            return STAT_GOOD_COLOR;
        } else if (value >= 30) {
            return STAT_WARNING_COLOR;
        } else {
            return STAT_DANGER_COLOR;
        }
    }

    /**
     * Reduces the villager's hunger by the specified amount.
     *
     * @param amount the amount to reduce hunger by
     */
    public void reduceHunger(double amount) {
        hunger = Math.max(0, hunger - amount);
    }

    /**
     * Gets the brain that controls this villager.
     *
     * @return the brain
     */
    public Brain getBrain() {
        return brain;
    }



    public Job getCurrentJob() {
        return currentJob;
    }

    public String getRole() {
        return currentJob.getTitle();
    }

    public Village getHome() {
        return home;
    }

    public float getSize() {
        return size;
    }

    public int getAge() {
        return age;
    }

    public double getAgeYears() {
        return age / 525600.0; // Minutes in a year (365 days * 24 hours * 60 minutes)
    }

    public boolean isAlive() {
        return alive;
    }

    public double getHealth() {
        return health;
    }

    public double getHunger() {
        return hunger;
    }

    public double getHappiness() {
        return happiness;
    }

    public Vector4f getProgressBarBgColor() {
        return progressBarBgColor;
    }

    public Vector4f getProgressBarFillColor() {
        return progressBarFillColor;
    }
}