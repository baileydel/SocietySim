package com.example.societysim.entity;

import com.example.societysim.ai.Behavior;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.job.Job;
import com.example.societysim.rendering.RenderUtils;
import com.example.societysim.rendering.Texture;
import com.example.societysim.rendering.TextureManager;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.tasks.LocationalTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.WanderTask;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.ui.components.ProgressBar;
import com.example.societysim.world.Area;
import com.example.societysim.world.GameWorld;
import org.joml.Vector2f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Random;

/**
 * Villager entity: represents a person in the simulation.
 * Handles movement, tasks, jobs, and stats tracking.
 * Updated to support hunger-based death.
 */
public class Villager extends Entity implements Selectable {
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
    private int age = 0;
    private double happiness = 100;

    // Hunger constants
    private static final double VILLAGER_HUNGER_INCREASE_RATE = 0.05; // Increased from 0.02 for faster testing
    private static final Vector4f DEAD_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 0.5f); // Gray color for dead villagers

    // Rendering properties
    private Vector4f progressBarBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f); // Gray
    private Vector4f progressBarFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f); // Green
    private ProgressBar taskProgressBar;

    public static final Vector4f STAT_GOOD_COLOR = new Vector4f(0.0f, 0.8f, 0.0f, 1.0f);
    public static final Vector4f STAT_WARNING_COLOR = new Vector4f(0.8f, 0.8f, 0.0f, 1.0f);
    public static final Vector4f STAT_DANGER_COLOR = new Vector4f(0.8f, 0.0f, 0.0f, 1.0f);
    
    // Texture support
    private static Texture villagerTexture = null;
    private static final String VILLAGER_TEXTURE_PATH = "src/main/resources/textures/villager.png";
    private boolean useTexture = true;

    /**
     * Gets the villager texture for rendering.
     */
    public static Texture getVillagerTexture() {
        return villagerTexture;
    }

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
        
        // Note: Villager texture is loaded during rendering system initialization
        // to ensure OpenGL context exists when creating textures
        
        // Initialize progress bar
        initializeProgressBar();
    }
    
    /**
     * Initializes the task progress bar component.
     */
    private void initializeProgressBar() {
        taskProgressBar = new ProgressBar(
            x, y - 5.0f, 
            size, 3.0f,
            progressBarBgColor, progressBarFillColor
        );
    }
    
    /**
     * Loads the villager texture (shared among all villagers).
     * Should be called during initialization, not during rendering.
     */
    public static void loadVillagerTexture() {
        if (villagerTexture == null) {
            villagerTexture = TextureManager.getInstance().loadTexture(VILLAGER_TEXTURE_PATH);
            if (villagerTexture != null) {
                System.out.println("Loaded villager texture: " + VILLAGER_TEXTURE_PATH);
            } else {
                System.out.println("Failed to load villager texture: " + VILLAGER_TEXTURE_PATH + " - using colored rendering");
            }
        }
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

        // Use villager-specific hunger rate instead of the base entity rate
        increaseHunger(VILLAGER_HUNGER_INCREASE_RATE);
        
        // Debug: Log hunger levels every 200 ticks (10 seconds at 20 TPS)
        if (age % 200 == 0) {
            System.out.println("Villager " + this + " hunger: " + String.format("%.1f", hunger) + "%");
        }

        // Check for death by hunger - call the parent method to handle death
        if (hunger >= 100) {
            decreaseHappiness(1);
            decreaseHealth(1);
        }

        if (health <= 0) {
            die();
            return;
        }

        // Update appearance based on state
        updateAppearance();

        // Update the brain
        brain.update();

        // Get the current task from the brain (if any)
        Task brainTask = brain != null ? brain.getCurrentTask() : null;

        // Handle current task (both movement and progression)
        if (brainTask != null) {
            // Handle movement for tasks that require location
            if (brainTask instanceof LocationalTask) {
                LocationalTask t = (LocationalTask) brainTask;
                
                // Move to center of the area instead of top-left corner
                Area area = t.getRequiredArea();
                targetX = area.getX() + area.getWidth() / 2;
                targetY = area.getY() + area.getHeight() / 2;
                
                applyMovement();
            }
            
            // Progress the task - this ensures task progression benefits from simulation speed
            if (brainTask.hasRequiredLocation()) {
                // Only progress task if at required location
                if (brainTask.isAtRequiredLocation(this)) {
                    brainTask.tick();
                }
            } else {
                // Progress non-locational tasks
                brainTask.tick();
            }
        }
        // Handle legacy tasks (for backward compatibility)
        else if (currentTask != null) {
            processLegacyTask();
        }
        // If no task is assigned at all, ensure movement continues
        else {
            // Continue movement to target if we're not there yet
            float distance = (float) Math.hypot(targetX - x, targetY - y);
            if (distance > 0.01f) {
                applyMovement();
            }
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
     * Updates the villager's stats based on time of day and conditions.
     *
     * @param calendar the calendar system for time tracking
     */
    private void updateStats(CalendarSystem calendar) {
        // Decrease happiness over time, increased when needs are not met
        double happinessDecayRate = 0.005;
        if (hunger > 70) happinessDecayRate *= 1.5; // Hungrier = less happy

        happiness = Math.max(0, happiness - happinessDecayRate);
    }

    /**
     * Updates basic stats without time considerations.
     */
    private void updateBasicStats() {
        // Decrease happiness over time
        happiness = Math.max(0, happiness - 0.005);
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
     */
    public void updateAppearance() {
        // If dead, use a gray color
        if (!alive) {
            setColor(DEAD_COLOR);
            return;
        }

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

    /**
     * Interrupts the current task if any.
     * This handles both brain tasks and legacy tasks.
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
     * Make the villager die from hunger.
     * Override the default die method to add villager-specific death logic.
     */
    @Override
    public void die() {
        if (!alive) return; // Already dead

        alive = false;

        // Cancel all tasks and behaviors
        interruptTask();

        // Log the death
        System.out.println("Villager " + (currentJob != null ? getRole() : "")
                + " died from hunger at age " + getAgeYears() + " years");

        // Update appearance to show death
        updateAppearance();
    }

    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip((float) mouseX + 10, (float) mouseY);

        // Basic info
        tooltip.addLine("Villager");
        tooltip.addLine("Role: " + getRole());

        // Show death status if applicable
        if (!alive) {
            tooltip.addLine("Status: Dead (Starved)");
            tooltip.addLine(String.format("Age at death: %.1f years", getAgeYears()));
            return tooltip;
        }

        // Get current task (prioritizing brain task over legacy task)
        Task currentTask = brain.getCurrentTask();
        if (currentTask == null) {
            currentTask = this.currentTask;
        }

        if (currentTask != null) {
            tooltip.addLine("Task: " + currentTask.getName());
            tooltip.addLine(String.format("Progress: %.1f%%", currentTask.getProgressFraction() * 100));

            // Location task status with destination info
            if (currentTask.hasRequiredLocation()) {
                if (currentTask.isAtRequiredLocation(this)) {
                    tooltip.addLine("At required location");
                } else {
                    tooltip.addLine("Moving to required location");
                    
                    // Show destination details
                    if (currentTask instanceof LocationalTask) {
                        LocationalTask locTask = (LocationalTask) currentTask;
                        Area building = locTask.getRequiredBuilding();
                        if (building != null) {
                            String buildingType = building.getClass().getSimpleName();
                            tooltip.addLine(String.format("Destination: %s at (%.0f, %.0f)", 
                                buildingType, targetX, targetY));
                        }
                    } else {
                        tooltip.addLine(String.format("Destination: (%.0f, %.0f)", targetX, targetY));
                    }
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

    // Override IRenderable methods to provide villager-specific implementations

    @Override
    public float[] getVertices() {
        // Return empty vertices to prevent batch rendering - villagers use custom texture rendering
        return new float[0];
    }

    @Override
    public int[] getIndices() {
        // Return empty indices to prevent batch rendering - villagers use custom texture rendering
        return new int[0];
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        if (!alive) {
            return DEAD_COLOR; // Always show dead color if not alive
        }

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
    public float[] getSize() {
        return new float[] {size, size, 0.0f};
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Render textured villager sprite if texture is available
        renderVillagerSprite(renderer, isSelected);
        
        // Call the base implementation for selection outline
        super.customRender(renderer, isSelected);

        // Skip path rendering if dead
        if (!alive) return;

        // Render task progress bar if enabled
        renderTaskProgressBar(renderer, isSelected);
        
        // Render pathfinding route if selected
        if (isSelected) {
            renderPathfindingRoute(renderer);
        }
    }
    
    /**
     * Renders the villager sprite using texture if available, otherwise colored rectangle.
     * 
     * @param renderer the world renderer
     * @param isSelected whether the villager is selected
     */
    private void renderVillagerSprite(WorldRenderer renderer, boolean isSelected) {
        Vector4f renderColor = getColor(isSelected);
        
        if (villagerTexture != null && villagerTexture.isLoaded() && useTexture) {
            // Enable texture for rendering
            renderer.setTexture(villagerTexture);
            
            // Use white color to show pure texture without color tinting
            Vector4f whiteColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
            if (isSelected) {
                // Slight cyan tint for selection
                whiteColor = new Vector4f(0.8f, 1.0f, 1.0f, 1.0f);
            }
            renderer.renderTexturedRectangle(x, y, size, size, whiteColor);
            
            // Disable texture after rendering
            renderer.disableTexture();
        } else {
            // Fallback to colored rectangle rendering
            renderer.renderRectangle(x, y, size, size, renderColor);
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

        // Only render if there's an active task that should show progress
        if (currentTask != null && !currentTask.isComplete() && shouldShowProgressBar(currentTask)) {
            float progress = (float) currentTask.getProgressFraction();

            // Update progress bar position and progress
            taskProgressBar.setPosition(x, y - 5.0f);
            taskProgressBar.setProgress(progress);

            // Make progress bar stand out more if selected
            if (isSelected) {
                taskProgressBar.setFillColor(new Vector4f(0.0f, 1.0f, 1.0f, 0.9f)); // Cyan
            } else {
                taskProgressBar.setFillColor(progressBarFillColor); // Reset to default
            }

            // Render the progress bar using the camera transform
            taskProgressBar.render(renderer.getCamera().getTransformMatrix());
        }
    }
    
    /**
     * Determines if a task should show a progress bar.
     * Movement tasks and instant tasks don't need progress bars.
     * 
     * @param task the task to check
     * @return true if the task should show a progress bar
     */
    private boolean shouldShowProgressBar(Task task) {
        if (task == null) return false;
        
        // Don't show progress bar for movement/wandering tasks
        if (task instanceof WanderTask) {
            return false;
        }
        
        // Don't show progress bar for tasks that use time-based completion 
        // but progress fraction isn't meaningful (like pathfinding to location)
        String taskName = task.getName().toLowerCase();
        if (taskName.contains("wander") || 
            taskName.contains("move") || 
            taskName.contains("walk") ||
            taskName.contains("travel")) {
            return false;
        }
        
        // Show progress bar for timed work tasks (cooking, harvesting, sleeping, etc.)
        return true;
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


    @Override
    protected GameWorld getGameWorld() {
        return (home != null) ? home.getGameWorld() : null;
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


    public double getHappiness() {
        return happiness;
    }

    public Vector4f getProgressBarBgColor() {
        return progressBarBgColor;
    }

    public Vector4f getProgressBarFillColor() {
        return progressBarFillColor;
    }
    
    /**
     * Gets the task progress bar component.
     * @return the progress bar component
     */
    public ProgressBar getTaskProgressBar() {
        return taskProgressBar;
    }
    
    /**
     * Renders the current pathfinding route for debugging.
     *
     * @param renderer the world renderer
     */
    private void renderPathfindingRoute(WorldRenderer renderer) {
        List<Vector2f> path = getCurrentPath();
        if (path.isEmpty()) {
            return;
        }
        
        // Color for pathfinding route (different from regular path)
        Vector4f pathColor = isStuck() ? 
            new Vector4f(1.0f, 0.0f, 0.0f, 0.8f) : // Red if stuck
            new Vector4f(0.0f, 1.0f, 1.0f, 0.8f);  // Cyan for normal path
        
        // Draw lines between waypoints
        Vector2f lastPoint = new Vector2f(x + size/2, y + size/2);
        for (int i = getCurrentWaypointIndex(); i < path.size(); i++) {
            Vector2f waypoint = path.get(i);
            
            // Draw line to this waypoint
            renderer.renderLine(lastPoint.x, lastPoint.y, waypoint.x, waypoint.y, pathColor, 2.0f);
            
            // Draw small circle at waypoint
            Vector4f waypointColor = (i == getCurrentWaypointIndex()) ?
                new Vector4f(0.0f, 1.0f, 0.0f, 1.0f) : // Green for current waypoint
                new Vector4f(1.0f, 1.0f, 0.0f, 1.0f);  // Yellow for future waypoints
            
            renderer.renderFilledCircle(waypoint.x, waypoint.y, 2.0f, 8, waypointColor);
            
            lastPoint = waypoint;
        }
        
        // Draw final line to target if different from last waypoint
        if (!path.isEmpty()) {
            Vector2f lastWaypoint = path.get(path.size() - 1);
            float distToTarget = (float) Math.hypot(targetX - lastWaypoint.x, targetY - lastWaypoint.y);
            if (distToTarget > 5.0f) {
                Vector4f targetColor = new Vector4f(1.0f, 0.5f, 0.0f, 0.8f); // Orange
                renderer.renderLine(lastWaypoint.x, lastWaypoint.y, targetX, targetY, targetColor, 1.0f);
            }
        }
        
        // Draw target marker with enhanced destination visualization
        Vector4f targetColor = new Vector4f(1.0f, 0.0f, 1.0f, 1.0f); // Magenta
        
        // Get task-specific information for enhanced visualization
        Task currentTask = getBrain().getCurrentTask();
        String destinationType = "Unknown";
        Vector4f destinationColor = targetColor;
        
        if (currentTask != null) {
            if (currentTask instanceof LocationalTask) {
                LocationalTask locTask = (LocationalTask) currentTask;
                Area building = locTask.getRequiredBuilding();
                if (building != null) {
                    destinationType = building.getClass().getSimpleName();
                    // Use different colors for different building types
                    if (destinationType.contains("Farm")) {
                        destinationColor = new Vector4f(0.0f, 0.8f, 0.0f, 1.0f); // Green for farms
                    } else if (destinationType.contains("House")) {
                        destinationColor = new Vector4f(0.8f, 0.4f, 0.0f, 1.0f); // Brown for houses
                    } else if (destinationType.contains("Mine")) {
                        destinationColor = new Vector4f(0.5f, 0.5f, 0.5f, 1.0f); // Gray for mines
                    } else {
                        destinationColor = new Vector4f(0.0f, 0.5f, 1.0f, 1.0f); // Blue for other buildings
                    }
                }
            } else {
                // Different color for general tasks
                destinationColor = new Vector4f(1.0f, 0.8f, 0.0f, 1.0f); // Gold for general tasks
            }
        }
        
        // Draw the target marker with task-specific color
        renderer.renderFilledCircle(targetX, targetY, 6.0f, 16, destinationColor);
        
        // Draw an outer ring to make it more visible
        renderer.renderCircle(targetX, targetY, 8.0f, 16, destinationColor, 2.0f);
        
        // Draw a pulsing effect by adding a larger, semi-transparent circle
        float pulseRadius = 12.0f + (float)(Math.sin(System.currentTimeMillis() * 0.005) * 3.0f);
        Vector4f pulseColor = new Vector4f(destinationColor.x, destinationColor.y, destinationColor.z, 0.3f);
        renderer.renderCircle(targetX, targetY, pulseRadius, 20, pulseColor, 1.0f);
    }

    // Selectable interface implementation
    @Override
    public String getDisplayName() {
        return "Villager #" + getId();
    }

    @Override
    public String getSelectionType() {
        return "Villager";
    }

    @Override
    public String getSelectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("Age: ").append(age);
        if (currentJob != null) {
            info.append(" | Job: ").append(currentJob.getTitle());
        }
        info.append(" | Hunger: ").append(String.format("%.1f", hunger));
        if (currentTask != null) {
            info.append(" | Task: ").append(currentTask.getName());
        }
        return info.toString();
    }

    /**
     * Override collision detection to use GameWorld wall collision detection.
     * This is crucial for proper pathfinding and movement.
     */
    @Override
    protected boolean hasWallCollision(float newX, float newY) {
        com.example.societysim.world.GameWorld world = getGameWorld();
        if (world == null) {
            return false; // No world, no collision
        }
        
        // Check collision with a small bounding box around the villager
        float villagerSize = this.size;
        return world.hasWallCollision(newX - villagerSize/2, newY - villagerSize/2, 
                                     villagerSize, villagerSize);
    }

}