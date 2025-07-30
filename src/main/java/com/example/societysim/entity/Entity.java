package com.example.societysim.entity;

import com.example.societysim.ai.BehaviorRegistry;
import com.example.societysim.ui.ITooltipProvider;
import com.example.societysim.engine.ITickable;

import com.example.societysim.ai.Brain;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.engine.Camera;
import org.joml.Vector2f;
import org.joml.Vector4f;
import com.example.societysim.world.GameWorld;
import com.example.societysim.world.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Base game entity. Tracks unique ID, position, inventory, basic movement,
 * path history, and per-tick lifecycle, including predicted future path.
 * Implements ITooltipProvider for consistent tooltip behavior.
 */
public abstract class Entity implements ITickable, ITooltipProvider, IRenderable {
    private static long nextId = 0;
    private final long id;
    protected float x, y;
    protected BoundingBox boundingBox;

    // Basic movement
    protected float speed = 1.0f;
    protected float targetX, targetY;
    
    // Pathfinding
    protected List<Vector2f> currentPath = new ArrayList<>();
    protected int currentWaypointIndex = 0;
    protected long lastPathCalculation = 0;
    protected static final long PATH_RECALCULATION_INTERVAL = 2000; // 2 seconds
    
    // Stuck detection
    protected Vector2f lastPosition = new Vector2f();
    protected float stuckDistance = 2.0f; // Distance threshold for being considered stuck
    protected long stuckStartTime = 0;
    protected static final long STUCK_TIME_THRESHOLD = 3000; // 3 seconds
    protected boolean isStuck = false;

    // Shared inventory for all entities
    protected final Inventory inventory = new Inventory();

    // AI brain
    protected Brain brain;

    // Health and hunger management
    protected boolean alive = true;
    protected double health = 100.0;      // Health (0-100)
    protected double hunger = 0.0;        // 0-100, higher = more hungry

    // Constants for health and hunger
    protected static final double MAX_HEALTH = 100.0;
    protected static final double MAX_HUNGER = 100.0;
    protected static final double HUNGER_INCREASE_RATE = 0.01;   // Base hunger increase per tick

    // Hunger thresholds for health effects
    protected static final double HUNGER_HEALTH_THRESHOLD = 70.0;  // Hunger level where health starts to decline
    protected static final double HEALTH_DECLINE_RATE = 0.01;     // How quickly health declines due to hunger
    protected static final double DEATH_HEALTH_THRESHOLD = 0.0;   // Health level where entity dies

    // History of past positions for rendering
    private final List<Vector2f> path = new ArrayList<>();
    private static final int MAX_PATH_POINTS = 100; // Limit path length for rendering efficiency

    // Visual properties
    protected Vector4f color = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // Default white
    protected Vector4f selectedColor = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f); // Gold for selection

    // Path rendering properties
    protected Vector4f pathColor = new Vector4f(0.7f, 0.7f, 0.7f, 0.5f); // Light gray, semi-transparent
    protected Vector4f futurePathColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.3f); // Darker gray, more transparent

    /**
     * Construct at given coordinates and record starting position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public Entity(double x, double y) {
        this.id = nextId++;
        this.x = (float) x;
        this.y = (float) y;
        this.targetX = this.x;
        this.targetY = this.y;
        path.add(new Vector2f(this.x, this.y));

        // Initialize pathfinding variables
        this.lastPosition = new Vector2f(this.x, this.y);

        // Initialize bounding box with default size
        float[] size = getSize();
        this.boundingBox = BoundingBox.fromPositionAndSize(this.x, this.y, size[0], size[1]);

        // Initialize brain
        this.brain = new Brain(this);

        // Register default behaviors
        BehaviorRegistry.registerBehaviors(this, brain);
    }

    /** Unique identifier. */
    public long getId() { return id; }

    /** Current X coordinate. */
    public float getX() { return x; }

    /** Current Y coordinate. */
    public float getY() { return y; }

    /**
     * Gets the target X-coordinate for this entity's movement.
     *
     * @return the target X-coordinate
     */
    public float getTargetX() {
        return targetX;
    }

    /**
     * Gets the target Y-coordinate for this entity's movement.
     *
     * @return the target Y-coordinate
     */
    public float getTargetY() {
        return targetY;
    }

    /**
     * Teleport to new coordinates and record in history.
     *
     * @param x the new x-coordinate
     * @param y the new y-coordinate
     */
    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;

        // Update bounding box position
        float[] size = getSize();
        this.boundingBox = BoundingBox.fromPositionAndSize(x, y, size[0], size[1]);

        // Add to path history
        path.add(new Vector2f(x, y));

        // Limit path length
        if (path.size() > MAX_PATH_POINTS) {
            path.remove(0);
        }
    }

    /** Access the entity's inventory. */
    public Inventory getInventory() { return inventory; }

    /**
     * Command the entity to move toward (tx,ty).
     *
     * @param tx the target x-coordinate
     * @param ty the target y-coordinate
     */
    public void moveTo(double tx, double ty) {
        this.targetX = (float) tx;
        this.targetY = (float) ty;
        
        // Clear current path and calculate new one
        currentPath.clear();
        currentWaypointIndex = 0;
        calculatePath();
    }

    /** Configure movement speed per tick. */
    public void setSpeed(float speed) { this.speed = speed; }

    /** Get the current movement speed. */
    public float getSpeed() { return speed; }
    
    /**
     * Gets the effective movement speed considering the simulation speed factor.
     * This makes villagers move visually faster when the game is sped up.
     * 
     * @return the effective speed including simulation speed multiplier
     */
    protected float getEffectiveSpeed() {
        // Get the game world to access simulation engine
        GameWorld world = getGameWorld();
        if (world != null && world.getSimulationEngine() != null) {
            int speedFactor = world.getSimulationEngine().getSpeedFactor();
            return speed * speedFactor;
        }
        
        // Fallback to normal speed if no access to simulation engine
        return speed;
    }

    /**
     * Apply one tick of pathfinding-based movement toward target.
     * Uses A* pathfinding to navigate around obstacles and includes stuck detection.
     */
    public void applyMovement() {
        // Update stuck detection
        updateStuckDetection();

        // Check if we need to recalculate path due to being stuck or time passing
        if (shouldRecalculatePath()) {
            calculatePath();
        }

        // Follow the current path
        if (!currentPath.isEmpty() && currentWaypointIndex < currentPath.size()) {
            Vector2f currentWaypoint = currentPath.get(currentWaypointIndex);
            moveTowardsWaypoint(currentWaypoint);
        } else if (isNearTarget()) {
            // We're close enough to the target, move directly
            moveDirectlyToTarget();
        } else {
            // No path and not near target, try to calculate a new path
            calculatePath();
        }
    }
    
    /**
     * Moves towards a specific waypoint.
     *
     * @param waypoint the waypoint to move towards
     */
    private void moveTowardsWaypoint(Vector2f waypoint) {
        float dx = waypoint.x - x;
        float dy = waypoint.y - y;
        float dist = (float) Math.hypot(dx, dy);
        
        // Get effective speed considering simulation speed factor
        float effectiveSpeed = getEffectiveSpeed();
        
        if (dist <= effectiveSpeed * 1.5f) {
            // Close enough to waypoint, move to next one
            currentWaypointIndex++;
            setPosition(waypoint.x, waypoint.y);
        } else {
            // Move towards waypoint
            float newX = x + effectiveSpeed * dx / dist;
            float newY = y + effectiveSpeed * dy / dist;
            
            // Use collision detection for waypoint movement
            if (!hasWallCollision(newX, newY)) {
                setPosition(newX, newY);
            } else {
                // Try moving with reduced speed to avoid getting too close to walls
                float reducedSpeed = effectiveSpeed * 0.5f;
                newX = x + reducedSpeed * dx / dist;
                newY = y + reducedSpeed * dy / dist;
                
                if (!hasWallCollision(newX, newY)) {
                    setPosition(newX, newY);
                } else {
                    // Still can't move, try to skip this waypoint
                    System.out.println("Entity " + id + " skipping waypoint due to collision");
                    currentWaypointIndex++;
                    markForPathRecalculation();
                }
            }
        }
    }
    
    /**
     * Moves directly towards the target (used when very close or no path available).
     */
    private void moveDirectlyToTarget() {
        float dx = targetX - x;
        float dy = targetY - y;
        float dist = (float) Math.hypot(dx, dy);
        
        // Get effective speed considering simulation speed factor
        float effectiveSpeed = getEffectiveSpeed();
        
        if (dist <= effectiveSpeed) {
            setPosition(targetX, targetY);
        } else {
            float newX = x + effectiveSpeed * dx / dist;
            float newY = y + effectiveSpeed * dy / dist;
            
            if (!hasWallCollision(newX, newY)) {
                setPosition(newX, newY);
            } else {
                // Hit obstacle, need to recalculate path
                calculatePath();
            }
        }
    }
    
    /**
     * Calculates a new path to the target using pathfinding.
     * Subclasses should override getGameWorld() to provide access to pathfinding.
     */
    protected void calculatePath() {
        GameWorld world = getGameWorld();
        if (world == null) {
            return; // No world access, fall back to direct movement
        }
        
        // Check if the distance is very short - if so, use direct movement
        float distanceToTarget = (float) Math.hypot(targetX - x, targetY - y);
        if (distanceToTarget <= speed * 4) { // Within 4 movement steps
            // For very short distances, clear path and use direct movement
            currentPath.clear();
            currentWaypointIndex = 0;
            isStuck = false;
            lastPathCalculation = System.currentTimeMillis();
            return;
        }
        
        List<Vector2f> newPath = world.findPath(x, y, targetX, targetY);
        if (!newPath.isEmpty()) {
            currentPath = newPath;
            currentWaypointIndex = 0;
            isStuck = false; // Reset stuck state when we find a path
        } else {
            // Pathfinding failed - try to find a clear path manually
            if (attemptDirectMovement()) {
                currentPath.clear();
                currentWaypointIndex = 0;
                isStuck = false;
            } else {
                // Try to find a nearby walkable position as target
                tryFindAlternativeTarget(world);
            }
        }
        
        lastPathCalculation = System.currentTimeMillis();
    }
    
    /**
     * Attempts to use direct movement if there are no obstacles in the way.
     *
     * @return true if direct movement is possible
     */
    private boolean attemptDirectMovement() {
        GameWorld world = getGameWorld();
        if (world == null) return true; // No collision detection available
        
        // Check if there are any walls between current position and target
        float dx = targetX - x;
        float dy = targetY - y;
        float distance = (float) Math.hypot(dx, dy);
        
        if (distance == 0) return true;
        
        // Sample points along the path to check for collisions
        int samples = Math.max(3, (int)(distance / 5.0f)); // Sample every 5 units
        for (int i = 1; i <= samples; i++) {
            float t = (float)i / samples;
            float checkX = x + dx * t;
            float checkY = y + dy * t;
            
            if (hasWallCollision(checkX, checkY)) {
                return false; // Obstacle found
            }
        }
        
        return true; // No obstacles found
    }
    
    /**
     * Tries to find an alternative target near the original target if pathfinding fails.
     *
     * @param world the game world
     */
    private void tryFindAlternativeTarget(GameWorld world) {
        // If we're stuck, try to "jitter" slightly to get unstuck
        if (isStuck) {
            attemptJitterMovement();
        }
        
        if (world.getPathfindingService() != null) {
            Vector2f nearestWalkable = world.getPathfindingService().findNearestWalkablePosition(targetX, targetY);
            if (nearestWalkable != null) {
                // Update target to the nearest walkable position
                targetX = nearestWalkable.x;
                targetY = nearestWalkable.y;
                System.out.println("Entity " + id + " retargeting to nearest walkable position: (" + targetX + "," + targetY + ")");
                
                // Try pathfinding again with the new target
                List<Vector2f> newPath = world.findPath(x, y, targetX, targetY);
                if (!newPath.isEmpty()) {
                    currentPath = newPath;
                    currentWaypointIndex = 0;
                    isStuck = false;
                    System.out.println("Entity " + id + " found alternative path with " + newPath.size() + " waypoints");
                }
            }
        }
    }

    /**
     * Attempts to move the entity slightly to get unstuck.
     * This method tries small random movements to help entities escape stuck situations.
     */
    private void attemptJitterMovement() {
        System.out.println("Entity " + id + " attempting jitter movement to get unstuck");
        
        // Try small random movements in different directions
        float jitterDistance = 2.0f;
        java.util.Random random = new java.util.Random();
        
        for (int attempts = 0; attempts < 8; attempts++) {
            double angle = (attempts * Math.PI * 2) / 8; // Try 8 directions evenly spaced
            float testX = x + (float)(Math.cos(angle) * jitterDistance);
            float testY = y + (float)(Math.sin(angle) * jitterDistance);
            
            if (!hasWallCollision(testX, testY)) {
                System.out.println("Entity " + id + " jittering from (" + x + "," + y + ") to (" + testX + "," + testY + ")");
                setPosition(testX, testY);
                isStuck = false;
                stuckStartTime = 0;
                markForPathRecalculation();
                break;
            }
        }
    }
    
    /**
     * Updates stuck detection by checking if the entity has moved recently.
     */
    private void updateStuckDetection() {
        float distanceMoved = (float) Math.hypot(x - lastPosition.x, y - lastPosition.y);
        
        // Check if entity is trying to move but hasn't moved much
        if (distanceMoved < 0.1f) { // Reduced threshold for better detection
            if (stuckStartTime == 0) {
                stuckStartTime = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - stuckStartTime > STUCK_TIME_THRESHOLD) {
                if (!isStuck) {
                    System.out.println("Entity " + id + " detected as stuck at (" + x + "," + y + ")");
                }
                isStuck = true;
            }
        } else {
            // Entity moved significantly, reset stuck detection
            stuckStartTime = 0;
            isStuck = false;
        }
        
        // Always update last position for next check
        lastPosition.set(x, y);
    }
    
    /**
     * Checks if the path should be recalculated.
     *
     * @return true if path should be recalculated
     */
    private boolean shouldRecalculatePath() {
        long currentTime = System.currentTimeMillis();
        return isStuck || 
               currentPath.isEmpty() || 
               (currentTime - lastPathCalculation > PATH_RECALCULATION_INTERVAL);
    }
    
    /**
     * Marks the entity for path recalculation on the next movement update.
     */
    private void markForPathRecalculation() {
        lastPathCalculation = 0; // Force recalculation
    }
    
    /**
     * Checks if the entity is near enough to the target to use direct movement.
     *
     * @return true if near the target
     */
    private boolean isNearTarget() {
        float distanceToTarget = (float) Math.hypot(targetX - x, targetY - y);
        return distanceToTarget <= speed * 3; // Within 3 movement steps
    }
    
    /**
     * Gets the game world for pathfinding access.
     * Subclasses should override this to provide access to the game world.
     *
     * @return the game world, or null if not available
     */
    protected GameWorld getGameWorld() {
        return null; // Default implementation - subclasses should override
    }
    
    /**
     * Gets the current pathfinding path for debugging/visualization.
     *
     * @return the current path as a list of waypoints
     */
    public List<Vector2f> getCurrentPath() {
        return new ArrayList<>(currentPath);
    }
    
    /**
     * Gets the current waypoint index.
     *
     * @return the current waypoint index
     */
    public int getCurrentWaypointIndex() {
        return currentWaypointIndex;
    }
    
    /**
     * Checks if the entity is currently stuck.
     *
     * @return true if the entity is stuck
     */
    public boolean isStuck() {
        return isStuck;
    }
    
    /**
     * Checks if moving to the specified position would cause a wall collision.
     * Subclasses should override this to provide access to the game world.
     *
     * @param newX the new x-coordinate
     * @param newY the new y-coordinate
     * @return true if there would be a collision
     */
    protected boolean hasWallCollision(float newX, float newY) {
        // Default implementation: no collision detection
        // Subclasses should override this
        return false;
    }

    /**
     * Gets the path history for rendering.
     *
     * @return the path history as a list of points
     */
    public List<Vector2f> getPath() {
        return new ArrayList<>(path);
    }

    /**
     * Compute a simple straight-line future path from current pos to target,
     * sampled at each speed-interval tick.
     *
     * @return a list of future path points
     */
    public List<Vector2f> computeFuturePath() {
        List<Vector2f> future = new ArrayList<>();
        float fx = x, fy = y;
        float dx = targetX - fx;
        float dy = targetY - fy;
        float dist = (float) Math.hypot(dx, dy);

        if (dist == 0) return future;

        int steps = (int) Math.ceil(dist / speed);
        float stepX = dx / steps;
        float stepY = dy / steps;

        for (int i = 1; i <= steps; i++) {
            future.add(new Vector2f(fx + stepX * i, fy + stepY * i));
        }

        return future;
    }

    /**
     * Gets the color for this entity.
     *
     * @param isSelected whether the entity is selected
     * @return the color as RGBA
     */
    @Override
    public Vector4f getColor(boolean isSelected) {
        if (isSelected) {
            return selectedColor;
        }
        return color;
    }

    /**
     * Sets the color for this entity.
     *
     * @param color the new color
     */
    public void setColor(Vector4f color) {
        this.color = color;
    }

    /**
     * Gets the color for rendering the path history.
     *
     * @return the path color as RGBA
     */
    public Vector4f getPathColor() {
        return pathColor;
    }

    /**
     * Gets the color for rendering the future path.
     *
     * @return the future path color as RGBA
     */
    public Vector4f getFuturePathColor() {
        return futurePathColor;
    }

    /**
     * Checks if a point is inside this entity using the bounding box.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the entity
     */
    public boolean isInside(float worldX, float worldY) {
        return boundingBox.contains(worldX, worldY);
    }

    /**
     * Gets the bounding box for this entity.
     *
     * @return the bounding box
     */
    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    /**
     * Gets the brain that controls this entity's AI.
     *
     * @return the brain
     */
    public Brain getBrain() {
        return brain;
    }

    /**
     * Per-tick update logic. Updates the brain and then lets subclasses
     * implement specific behavior.
     */
    @Override
    public void tick() {
        // Don't process anything if not alive
        if (!alive) return;
        // Update the brain first
        if (brain != null) {
            brain.update();
        }
    }

    /**
     * Increases the entity's hunger by the specified amount.
     *
     * @param amount the amount to increase hunger by
     */
    public void increaseHunger(double amount) {
        hunger = Math.min(MAX_HUNGER, hunger + amount);
    }

    /**
     * Reduces the entity's hunger by the specified amount.
     *
     * @param amount the amount to reduce hunger by
     */
    public void reduceHunger(double amount) {
        hunger = Math.max(0, hunger - amount);
    }

    /**
     * Increases the entity's health by the specified amount.
     *
     * @param amount the amount to increase health by
     */
    public void increaseHealth(double amount) {
        health = Math.min(MAX_HEALTH, health + amount);
    }

    /**
     * Decreases the entity's health by the specified amount.
     *
     * @param amount the amount to decrease health by
     */
    public void decreaseHealth(double amount) {
        health -= amount;
    }

    /**
     * Makes the entity die.
     */
    public void die() {
        alive = false;
        System.out.println("Entity #" + id + " died from starvation!");
    }

    /**
     * Checks if this entity is alive.
     *
     * @return true if the entity is alive, false if dead
     */
    public boolean isAlive() {
        return alive;
    }

    /**
     * Gets the current hunger level of this entity.
     *
     * @return the hunger level (0-100)
     */
    public double getHunger() {
        return hunger;
    }

    /**
     * Gets the current health level of this entity.
     *
     * @return the health level (0-100)
     */
    public double getHealth() {
        return health;
    }

    /**
     * ITooltipProvider implementation:
     * Default implementation that checks if mouse is over this entity.
     */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);

        return isInside(worldX, worldY);
    }

    /**
     * ITooltipProvider implementation:
     * Create a basic tooltip with entity information.
     * Subclasses should override to provide specific tooltip content.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        // Create a basic tooltip with entity ID
        Tooltip tooltip = new Tooltip((float) mouseX + 10, (float) mouseY)
                .addLine("Entity #" + id);

        // Add alive/dead status
        if (!alive) {
            tooltip.addLine("Status: Dead");
        } else {
            tooltip.addLine("Status: Alive");
            tooltip.addLine(String.format("Health: %.0f%%", health));
            tooltip.addLine(String.format("Hunger: %.0f%%", hunger));
        }

        return tooltip;
    }

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Provide default vertices (simple quad)
        float size = getSize()[0]; // Use consistent size from getSize
        return new float[] {
                0, 0, 0,           // Top-left
                size, 0, 0,        // Top-right
                size, size, 0,     // Bottom-right
                0, size, 0         // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Default indices for a quad (two triangles)
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public float[] getPosition() {
        return new float[] {x, y, 0.0f};
    }

    @Override
    public float[] getSize() {
        // Default size for generic entities - subclasses should override
        float size = 10.0f;
        return new float[] {size, size, 0.0f};
    }

    @Override
    public RenderableType getType() {
        return RenderableType.ENTITY;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Default implementation just adds a selection outline if selected
        if (isSelected) {
            // Get entity size from the getSize method
            float[] size = getSize();
            renderer.renderOutline(x, y, size[0], size[1], selectedColor, 2.0f);
        }
    }
}