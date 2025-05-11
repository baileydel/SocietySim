package com.example.societysim.entity;


import com.example.societysim.ai.Behavior;
import com.example.societysim.ai.Brain;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.job.Job;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.tasks.LocationalTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.engine.CalendarSystem;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Villager entity: represents a person in the simulation.
 * Handles movement, tasks, jobs, and stats tracking.
 * Updated to implement IRenderable for unified rendering.
 */
public class Villager extends Entity implements IRenderable {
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
        float startX = home.getX() + random.nextFloat() * home.getSizeF();
        float startY = home.getY() + random.nextFloat() * home.getSizeF();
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
            float explorationRadius = home.getSizeF() * 2;

            float centerX = home.getX() + home.getSizeF() / 2;
            float centerY = home.getY() + home.getSizeF() / 2;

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

        brain.update();

        // Get the current task from the brain (if any)
        Task brainTask = brain != null ? brain.getCurrentTask() : null;

        // Handle movement for brain tasks that require location
        if (brainTask instanceof LocationalTask) {
            LocationalTask t = (LocationalTask) brainTask;

            targetX = t.getRequiredBuilding().getX();
            targetY = t.getRequiredBuilding().getY();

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


    @Override
    public float[] getVertices() {
        // Simple quad for villager
        float s = size; // The villager's size
        return new float[] {
                0, 0, 0,           // Top-left
                s, 0, 0,           // Top-right
                s, s, 0,           // Bottom-right
                0, s, 0            // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Two triangles forming a quad
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        if (isSelected) {
            return new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // Cyan for selection
        }

        // If sleeping, use a different color
        if (isSleeping()) {
            return new Vector4f(0.5f, 0.5f, 0.7f, 1.0f); // Blue-ish for sleeping
        }

        // If the villager has a job, use the job color
        if (currentJob != null) {
            return currentJob.getColor();
        }

        // Default color (sandy brown for no job)
        return new Vector4f(0.956f, 0.643f, 0.376f, 1.0f);
    }

    @Override
    public float[] getPosition() {
        return new float[] {x, y, 0.0f};
    }

    @Override
    public float[] getSize() {
        return new float[] {size, size, 0.0f};
    }

    @Override
    public RenderableType getType() {
        return RenderableType.ENTITY;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Render movement path if enabled
        renderPath(renderer, isSelected);


        // Render task progress bar if enabled
        renderTaskProgressBar(renderer, isSelected);


        // Selection highlight
        if (isSelected) {
            renderer.renderOutline(x, y, size, size, new Vector4f(0.0f, 1.0f, 1.0f, 1.0f), 2.0f);
        }
    }

    /**
     * Renders the path from a villager to its current movement target.
     *
     * @param renderer the renderer
     * @param isSelected whether the villager is selected
     */
    private void renderPath(WorldRenderer renderer, boolean isSelected) {
        // Only render movement path if villager is moving
        Task currentTask = getBrain().getCurrentTask();
        if (currentTask == null) {
            currentTask = getTask();
        }

        // Skip if there's a locational task (that path takes precedence)
        if (currentTask != null && currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(this)) {
            renderTaskLocationPath(renderer, currentTask, isSelected);
            return;
        }

        // Calculate current distance to target
        float startX = x + size / 2;
        float startY = y + size / 2;
        float targetX = this.targetX;
        float targetY = this.targetY;
        float distance = (float) Math.hypot(targetX - startX, targetY - startY);

        // Only render path if target is far enough away
        if (distance > size * 2) {
            // Determine path color - brighter if selected
            Vector4f pathColor = isSelected
                    ? new Vector4f(0.0f, 1.0f, 1.0f, 0.6f)  // Cyan for selected
                    : new Vector4f(0.6f, 0.6f, 0.6f, 0.4f); // Light gray for others

            // Helper methods for paths now in renderer
            renderer.renderPath(startX, startY, targetX, targetY, pathColor, 1.5f);

            // Draw filled circle at destination
            float circleRadius = isSelected ? 6.0f : 4.0f;
            renderer.renderFilledCircle(targetX, targetY, circleRadius, 12, pathColor);
        }
    }

    /**
     * Renders the path from a villager to its required task location.
     *
     * @param renderer the renderer
     * @param task the task with a required location
     * @param isSelected whether the villager is selected
     */
    private void renderTaskLocationPath(WorldRenderer renderer, Task task, boolean isSelected) {
        if (task.hasRequiredLocation() && !task.isAtRequiredLocation(this)) {
            // Get the position of the required building from the task
            if (task instanceof LocationalTask) {
                LocationalTask locTask = (LocationalTask) task;

                // Get building location
                Building building = locTask.getRequiredBuilding();

                // Calculate building center
                float buildingCenterX = building.getX() + building.getWidth() / 2;
                float buildingCenterY = building.getY() + building.getHeight() / 2;

                // Calculate villager center
                float villagerCenterX = x + size / 2;
                float villagerCenterY = y + size / 2;

                // Determine path color - task paths are yellow/gold
                Vector4f pathColor = isSelected
                        ? new Vector4f(1.0f, 0.84f, 0.0f, 0.8f)  // Gold for selected
                        : new Vector4f(1.0f, 0.84f, 0.0f, 0.5f); // Lighter gold for others

                // Draw dashed path line
                renderer.renderPath(
                        villagerCenterX, villagerCenterY,
                        buildingCenterX, buildingCenterY,
                        pathColor, 2.0f
                );

                // Draw filled circle at destination (larger for task paths)
                float circleRadius = isSelected ? 8.0f : 6.0f;
                renderer.renderFilledCircle(
                        buildingCenterX, buildingCenterY, circleRadius, 12,
                        pathColor
                );
            }
        }
    }

    /**
     * Renders a progress bar for a villager's current task.
     *
     * @param renderer the renderer
     * @param isSelected whether the villager is selected
     */
    private void renderTaskProgressBar(WorldRenderer renderer, boolean isSelected) {
        // Get the villager's current task (prioritizing brain task over legacy task)
        Task currentTask = getBrain().getCurrentTask();
        if (currentTask == null) {
            currentTask = getTask();
        }

        // Only render if there's an active task
        if (currentTask != null && !currentTask.isComplete()) {
            float progress = (float) currentTask.getProgressFraction();

            // Position the progress bar above the villager
            float barX = x;
            float barY = y - 5.0f;
            float barWidth = size;
            float barHeight = 3.0f;

            // Get villager's custom progress bar colors if available, otherwise use defaults
            Vector4f bgColor = progressBarBgColor;
            Vector4f fillColor = progressBarFillColor;

            // Make progress bar stand out more if selected
            if (isSelected) {
                fillColor = new Vector4f(0.0f, 1.0f, 1.0f, 0.9f); // Cyan
            }

            // Render the progress bar
            renderer.renderProgressBar(
                    barX, barY, barWidth, barHeight,
                    progress, bgColor, fillColor
            );
        }
    }

    public Job getCurrentJob() {
        return currentJob;
    }

    public String getRole() {
        return currentJob != null ? currentJob.getTitle() : "Villager";
    }

    public Village getHome() {
        return home;
    }

    public float getSizeF() {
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