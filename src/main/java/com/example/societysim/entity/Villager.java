package com.example.societysim.entity;


import com.example.societysim.ItemStack;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.job.Job;
import com.example.societysim.tasks.Brain;
import com.example.societysim.tasks.Task;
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
     * Updates the villager's appearance (color) based on their role.
     */
    private void updateAppearance() {
        switch (role) {
            case "Farmer":
                setColor(new Vector4f(0.133f, 0.545f, 0.133f, 1.0f)); // Forest green
                break;
            case "Baker":
                setColor(new Vector4f(0.823f, 0.411f, 0.117f, 1.0f)); // Chocolate brown
                break;
            default:
                setColor(new Vector4f(0.956f, 0.643f, 0.376f, 1.0f)); // Sandy brown
                break;
        }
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
     * Processes one simulation tick for this villager.
     * Handles movement, tasks, and stat updates.
     */
    @Override
    public void tick() {
        if (!alive) return;

        // Call the parent tick method to update the brain
        super.tick();

        // Age the villager
        age++;

        // For backward compatibility, update currentTask from brain
        currentTask = brain.getCurrentTask();

        // Process current job (legacy support)
        if (currentJob != null) {
            currentJob.tick();
        }

        // If no task from brain, use legacy task processing
        if (brain.getCurrentTask() == null) {
            // Legacy task processing
            if (currentTask != null) {
                processTask();
            } else {
                // No current task, continue movement
                processMovement();
            }
        }

        // Update stats
        updateStats();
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
     * Updates the villager's stats (hunger, stamina, happiness).
     */
    private void updateStats() {
        // Increase hunger over time
        hunger = Math.min(100, hunger + 0.01);

        // Decrease stamina over time
        stamina = Math.max(0, stamina - 0.02);

        // Decrease happiness over time
        happiness = Math.max(0, happiness - 0.005);

        // Check for death conditions (not implemented)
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
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip((float) mouseX + 10, (float) mouseY);

        // Basic info
        tooltip.addLine("Villager");
        tooltip.addLine("Role: " + role);

        // Task info from brain or legacy system
        Task currentTask = brain.getCurrentTask();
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
        } else {
            tooltip.addLine("Idle");
        }

        // Stats
        tooltip.addLine(String.format("Age: %.1f years", getAgeYears()));
        tooltip.addLine(String.format("Health: %.0f%%", health));
        tooltip.addLine(String.format("Hunger: %.0f%%", hunger));
        tooltip.addLine(String.format("Stamina: %.0f%%", stamina));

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