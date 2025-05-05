package com.example.societysim.entity;


import com.example.societysim.CalendarSystem;
import com.example.societysim.IPlantable;
import com.example.societysim.Item;
import com.example.societysim.ItemStack;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.job.Job;
import com.example.societysim.tasks.*;
import com.example.societysim.ui.Tooltip;
import org.joml.Matrix4f;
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
    private String role;

    // Job and task management (legacy support)
    private Job currentJob;
    private Task currentTask;

    // Stats tracking
    private boolean alive = true;
    private int age = 0;
    private double health = 100;
    private double hunger = 0;
    private double stamina = 100;
    private double happiness = 100;

    // AI brain
    private final Brain brain;

    // Rendering properties
    private Vector4f progressBarBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f); // Gray
    private Vector4f progressBarFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f); // Green

    // Panel rendering constants
    private static final float PANEL_PADDING = 10.0f;
    private static final float LINE_HEIGHT = 20.0f;
    private static final float PANEL_WIDTH = 280.0f;
    private static final Vector4f PANEL_BG_COLOR = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
    private static final Vector4f TEXT_COLOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector4f TITLE_COLOR = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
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
        super(0, 0); // Initial position will be set below

        this.home = home;
        this.size = (float) size;
        this.role = "Villager"; // Default role
        this.currentTask = null;

        // Initialize the brain
        this.brain = new Brain(this);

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
        // Start in the village for initial positioning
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

    /**
     * Enhanced tick method for the Villager class with brain as priority.
     * This should replace the existing tick method in Villager.
     */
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

        // For backward compatibility, update currentTask from brain
        Task brainTask = brain.getCurrentTask();
        if (brainTask != null) {
            // Brain has a task, no need to use legacy system
            currentTask = null;

            // If we're not in a sleeping task, decay stamina based on activity
            if (!(brainTask instanceof SleepingTask)) {
                decreaseStamina(0.01); // Slight stamina decrease for active villagers
            }
        } else {
            // No brain task, fall back to legacy task processing
            if (currentTask != null) {
                processTask();
            } else {
                // No task assigned, pick a new destination if not moving
                float distance = (float) Math.hypot(targetX - x, targetY - y);
                if (distance < 0.1f) {
                    pickNewTarget();
                }

                // Continue movement
                processMovement();
            }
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
            Task currentTask = brain.getCurrentTask();
            if (currentTask != null) {
                System.out.println(this + " Task: " + currentTask.getName() +
                        " - Progress: " + Math.round(currentTask.getProgressFraction() * 100) + "%");
            } else {
                System.out.println(this + " is idle, looking for tasks...");
            }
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
        status.append("\nStats: Stamina=").append(Math.round(stamina))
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

        // Decrease stamina over time, more during day, less at night
        int hour = calendar.getHour();
        boolean isNightTime = (hour >= 22 || hour < 6);

        double staminaDecayRate;
        if (isNightTime && isSleeping()) {
            staminaDecayRate = -0.15; // Restore stamina while sleeping at night
        } else if (isNightTime) {
            staminaDecayRate = 0.01; // Slower decay at night
        } else {
            staminaDecayRate = 0.03; // Normal decay during the day
        }

        // Apply stamina change with protection against going out of range
        stamina = Math.max(0, Math.min(100, stamina - staminaDecayRate));

        // Decrease happiness over time, increased when needs are not met
        double happinessDecayRate = 0.005;
        if (hunger > 70) happinessDecayRate *= 1.5; // Hungrier = less happy
        if (stamina < 30) happinessDecayRate *= 1.5; // More tired = less happy

        happiness = Math.max(0, happiness - happinessDecayRate);

        // Check for death conditions (not implemented)
        // For now, just set a minimum health value
        health = Math.max(30, health);
    }

    /**
     * Increases the villager's stamina by the specified amount.
     * Ensures stamina stays within the valid range (0-100).
     *
     * @param amount the amount to increase stamina by
     */
    public void increaseStamina(double amount) {
        stamina = Math.min(100, stamina + amount);
    }

    private void updateBasicStats() {
        // Increase hunger over time
        hunger = Math.min(100, hunger + 0.01);

        // Decrease stamina over time
        stamina = Math.max(0, stamina - 0.02);

        // Decrease happiness over time
        happiness = Math.max(0, happiness - 0.005);

        // Check for death conditions (not implemented)
        // For now, just set a minimum health value
        health = Math.max(30, health);
    }

    /**
     * Decreases the villager's stamina by the specified amount.
     * Ensures stamina stays within the valid range (0-100).
     *
     * @param amount the amount to decrease stamina by
     */
    public void decreaseStamina(double amount) {
        stamina = Math.max(0, stamina - amount);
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
            setColor(new org.joml.Vector4f(0.5f, 0.5f, 0.7f, 1.0f)); // Blue-ish for sleeping
            return;
        }

        // Otherwise use normal role-based colors
        switch (role) {
            case "Farmer":
                setColor(new org.joml.Vector4f(0.133f, 0.545f, 0.133f, 1.0f)); // Forest green
                break;
            case "Baker":
                setColor(new org.joml.Vector4f(0.823f, 0.411f, 0.117f, 1.0f)); // Chocolate brown
                break;
            default:
                setColor(new org.joml.Vector4f(0.956f, 0.643f, 0.376f, 1.0f)); // Sandy brown
                break;
        }
    }

    /**
     * Assigns a new task to this villager, interrupting any current task.
     * This method is maintained for backward compatibility.
     *
     * @param task the task to assign
     */
    public void assignTask(Task task) {
        // Clear any brain tasks
        brain.clearTasks();

        // Interrupt current task if any
        interruptTask();

        // Set villager reference in the task
        task.setAssignedEntity(this);

        // Allow job to modify task if applicable
        if (currentJob != null) {
            currentJob.modifyTask(task);
        }

        // Set as current task
        this.currentTask = task;
    }

    /**
     * Forces the villager to perform a farming task for debugging purposes.
     * This can be called from the UI or from a key press to ensure tasks work.
     * Add this method to the Villager class.
     */
    public void forceFarmTask() {
        // First, clear any current tasks
        brain.clearTasks();
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
        }

        // Find a farm to work on
        Farm targetFarm = null;
        for (Building building : home.getBuildings()) {
            if (building instanceof Farm) {
                targetFarm = (Farm) building;
                break;
            }
        }

        if (targetFarm == null) {
            System.out.println("No farm found for " + this);
            return;
        }

        // Try to create a task based on farm state
        Task farmTask = null;
        try {
            if (targetFarm.hasProduceReady()) {
                farmTask = new HarvestTask(this, targetFarm);
                System.out.println("Forcing HARVEST task for " + this);
            } else if (targetFarm.canPlant()) {
                // Ensure we have seeds
                IPlantable cropType = targetFarm.getCropType();
                Item seedItem = cropType.getSeedItem();
                int seedCount = getInventory().getCount(seedItem);

                if (seedCount < cropType.getSeedsPerBatch()) {
                    // Add seeds if needed
                    getInventory().add(seedItem, 5);
                    System.out.println("Added seeds to " + this);
                }

                farmTask = new PlantTask(this, targetFarm);
                System.out.println("Forcing PLANT task for " + this);
            } else {
                System.out.println("Farm not ready for planting or harvesting");
            }
        } catch (Exception e) {
            System.out.println("Error creating farm task: " + e.getMessage());
        }

        // Assign the task with high priority
        if (farmTask != null) {
            brain.addTask(farmTask, 100);
        } else {
            System.out.println("Could not create farm task for " + this);
        }
    }

    /**
     * Interrupts the current task if any.
     */
    public void interruptTask() {
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
        }

        // Also clear brain tasks
        brain.clearTasks();
    }

    /**
     * Sets the villager's job, updating their role to match.
     *
     * @param job the new job
     */
    public void setJob(Job job) {
        // Clean up existing job if any
        if (currentJob != null) {
            currentJob = null;
        }

        // Assign new job
        this.currentJob = job;

        if (job != null) {
            // Initialize job with this villager
            job.assignTo(this);

            // Update role to match job title
            this.role = job.getTitle();

            // Update appearance based on new role
            updateAppearance();
        }
    }

    /**
     * Sets the role of this villager.
     *
     * @param role the new role
     */
    public void setRole(String role) {
        this.role = role;
        updateAppearance();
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
        tooltip.addLine("Role: " + role);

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
        } else if (isSleeping()) {
            tooltip.addLine("Sleeping");
        } else {
            tooltip.addLine("Idle - Seeking task");
        }

        // Stats
        tooltip.addLine(String.format("Age: %.1f years", getAgeYears()));
        tooltip.addLine(String.format("Health: %.0f%%", health));
        tooltip.addLine(String.format("Hunger: %.0f%%", hunger));
        tooltip.addLine(String.format("Stamina: %.0f%%", stamina));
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
     * Renders an information panel for this villager.
     * This method should be called when the villager is selected.
     *
     * @param x the x-coordinate to render the panel
     * @param y the y-coordinate to render the panel
     * @param textRenderer the text renderer to use
     * @param projectionMatrix the projection matrix for rendering
     */
    public void renderInfoPanel(float x, float y, com.example.societysim.rendering.TextRenderer textRenderer, Matrix4f projectionMatrix) {
        // Calculate panel dimensions
        float contentHeight = calculatePanelHeight();
        float panelHeight = contentHeight + PANEL_PADDING * 2;

        // Render panel background
        com.example.societysim.rendering.RenderUtils.renderRectangle(
                x, y, PANEL_WIDTH, panelHeight, PANEL_BG_COLOR, projectionMatrix);

        // Set text position to the left edge of the panel plus padding
        float textX = x + PANEL_PADDING;
        float textY = y + PANEL_PADDING;

        // Render title
        textRenderer.renderText("Villager: " + role, textX, textY, 0.6f, TITLE_COLOR);
        textY += LINE_HEIGHT * 1.2f;

        // Render basic info section
        textRenderer.renderText("Basic Information", textX, textY, 0.5f, TITLE_COLOR);
        textY += LINE_HEIGHT;
        textRenderer.renderText("Age: " + String.format("%.1f years", getAgeYears()), textX, textY, 0.5f, TEXT_COLOR);
        textY += LINE_HEIGHT;

        // Render stats section
        textRenderer.renderText("Stats", textX, textY, 0.5f, TITLE_COLOR);
        textY += LINE_HEIGHT;

        // Health stat with color based on value
        Vector4f healthColor = getStatColor(health);
        textRenderer.renderText("Health: " + String.format("%.0f%%", health), textX, textY, 0.5f, healthColor);
        textY += LINE_HEIGHT;

        // Hunger stat with color
        Vector4f hungerColor = getStatColor(100 - hunger); // Invert hunger for color (lower hunger is better)
        textRenderer.renderText("Hunger: " + String.format("%.0f%%", hunger), textX, textY, 0.5f, hungerColor);
        textY += LINE_HEIGHT;

        // Stamina stat with color
        Vector4f staminaColor = getStatColor(stamina);
        textRenderer.renderText("Stamina: " + String.format("%.0f%%", stamina), textX, textY, 0.5f, staminaColor);
        textY += LINE_HEIGHT;

        // Happiness stat with color
        Vector4f happinessColor = getStatColor(happiness);
        textRenderer.renderText("Happiness: " + String.format("%.0f%%", happiness), textX, textY, 0.5f, happinessColor);
        textY += LINE_HEIGHT;

        // Render current task section
        textY += LINE_HEIGHT * 0.5f;
        textRenderer.renderText("Current Activity", textX, textY, 0.5f, TITLE_COLOR);
        textY += LINE_HEIGHT;

        Task task = brain.getCurrentTask();
        if (task != null) {
            textRenderer.renderText("Task: " + task.getName(), textX, textY, 0.5f, TEXT_COLOR);
            textY += LINE_HEIGHT;

            // Task progress information
            float progress = (float)task.getProgressFraction();
            textRenderer.renderText("Progress: " + String.format("%.1f%%", progress * 100), textX, textY, 0.5f, TEXT_COLOR);
            textY += LINE_HEIGHT;

            // Additional task info if available
            if (task.hasRequiredLocation()) {
                if (task.isAtRequiredLocation(this)) {
                    textRenderer.renderText("At required location", textX, textY, 0.5f, STAT_GOOD_COLOR);
                } else {
                    textRenderer.renderText("Moving to required location", textX, textY, 0.5f, STAT_WARNING_COLOR);
                }
                textY += LINE_HEIGHT;
            }
        } else {
            textRenderer.renderText("Idle", textX, textY, 0.5f, TEXT_COLOR);
            textY += LINE_HEIGHT;
        }

        // Render inventory section if needed
        if (!inventory.getStacks().isEmpty()) {
            textY += LINE_HEIGHT * 0.5f;
            textRenderer.renderText("Inventory", textX, textY, 0.5f, TITLE_COLOR);
            textY += LINE_HEIGHT;

            for (ItemStack stack : inventory.getStacks()) {
                textRenderer.renderText(stack.toString(), textX, textY, 0.5f, TEXT_COLOR);
                textY += LINE_HEIGHT;
            }
        }
    }

    /**
     * Calculates the height of the panel content.
     *
     * @return the height of the panel content
     */
    private float calculatePanelHeight() {
        float height = 0;

        // Title
        height += LINE_HEIGHT * 1.2f;

        // Basic info section
        height += LINE_HEIGHT; // Section header
        height += LINE_HEIGHT; // Age

        // Stats section
        height += LINE_HEIGHT; // Section header
        height += LINE_HEIGHT * 4; // Health, hunger, stamina, happiness

        // Current task section
        height += LINE_HEIGHT * 1.5f; // Section header with spacing

        Task task = brain.getCurrentTask();
        if (task != null) {
            height += LINE_HEIGHT; // Task name
            height += LINE_HEIGHT; // Progress

            if (task.hasRequiredLocation()) {
                height += LINE_HEIGHT; // Location status
            }
        } else {
            height += LINE_HEIGHT; // "Idle" text
        }

        // Inventory section if needed
        if (!inventory.getStacks().isEmpty()) {
            height += LINE_HEIGHT * 1.5f; // Section header with spacing
            height += LINE_HEIGHT * inventory.getStacks().size(); // Items
        }

        return height;
    }

    // Removed renderStatBar method as it's no longer needed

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

    // ===== Getters and Setters =====

    public Task getTask() {
        return currentTask != null ? currentTask : brain.getCurrentTask();
    }

    public Job getCurrentJob() {
        return currentJob;
    }

    public String getRole() {
        return role;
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

    public double getStamina() {
        return stamina;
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