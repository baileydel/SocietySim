package com.example.societysim.pathfinding;

import com.example.societysim.world.GameWorld;
import org.joml.Vector2f;

import java.util.List;

/**
 * Service class that provides pathfinding capabilities for the game world.
 * Manages the pathfinding grid and A* algorithm for entity navigation.
 */
public class PathfindingService {
    private final GameWorld gameWorld;
    private final PathfindingGrid grid;
    private final AStarPathfinder pathfinder;
    
    // Grid configuration
    private static final float CELL_SIZE = 8.0f; // Size of each grid cell in world units
    private static final float WORLD_WIDTH = 2000.0f; // World width to cover
    private static final float WORLD_HEIGHT = 2000.0f; // World height to cover
    private static final float WORLD_OFFSET_X = -1000.0f; // World offset to center grid
    private static final float WORLD_OFFSET_Y = -1000.0f; // World offset to center grid
    
    // Performance settings
    private long lastUpdateTime = 0;
    private static final long UPDATE_INTERVAL_MS = 1000; // Update grid every second
    
    /**
     * Creates a new pathfinding service.
     *
     * @param gameWorld the game world to provide pathfinding for
     */
    public PathfindingService(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        this.grid = new PathfindingGrid(gameWorld, WORLD_WIDTH, WORLD_HEIGHT, 
                                       CELL_SIZE, WORLD_OFFSET_X, WORLD_OFFSET_Y);
        this.pathfinder = new AStarPathfinder(grid);
        
        System.out.println("Pathfinding service initialized with grid size: " + 
                         grid.getGridWidth() + "x" + grid.getGridHeight());
    }
    
    /**
     * Finds a path from start to end coordinates.
     *
     * @param startX start world x-coordinate
     * @param startY start world y-coordinate
     * @param endX end world x-coordinate
     * @param endY end world y-coordinate
     * @return list of waypoints representing the path, or empty list if no path found
     */
    public List<Vector2f> findPath(float startX, float startY, float endX, float endY) {
        updateGridIfNeeded();
        return pathfinder.findPath(startX, startY, endX, endY);
    }
    
    /**
     * Checks if there's a direct path between two points (no obstacles).
     *
     * @param startX start world x-coordinate
     * @param startY start world y-coordinate
     * @param endX end world x-coordinate
     * @param endY end world y-coordinate
     * @return true if a direct path exists
     */
    public boolean hasDirectPath(float startX, float startY, float endX, float endY) {
        updateGridIfNeeded();
        return pathfinder.hasDirectPath(startX, startY, endX, endY);
    }
    
    /**
     * Checks if a world position is walkable.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return true if the position is walkable
     */
    public boolean isWalkable(float worldX, float worldY) {
        updateGridIfNeeded();
        return grid.isWalkable(worldX, worldY);
    }
    
    /**
     * Finds the nearest walkable position to the given coordinates.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return the nearest walkable position, or null if none found nearby
     */
    public Vector2f findNearestWalkablePosition(float worldX, float worldY) {
        updateGridIfNeeded();
        PathNode nearestNode = grid.findNearestWalkableNode(worldX, worldY, 10);
        if (nearestNode != null) {
            return new Vector2f(grid.gridToWorldX(nearestNode.x), 
                              grid.gridToWorldY(nearestNode.y));
        }
        return null;
    }
    
    /**
     * Forces an immediate update of the pathfinding grid.
     * Call this when walls or buildings are added/removed.
     */
    public void forceGridUpdate() {
        grid.updateWalkability();
        lastUpdateTime = System.currentTimeMillis();
        System.out.println("Pathfinding grid updated");
    }
    
    /**
     * Updates the grid if enough time has passed since the last update.
     * This helps keep the pathfinding current while avoiding excessive computation.
     */
    private void updateGridIfNeeded() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastUpdateTime > UPDATE_INTERVAL_MS) {
            grid.updateWalkability();
            lastUpdateTime = currentTime;
        }
    }
    
    /**
     * Gets the pathfinding grid for advanced usage.
     *
     * @return the pathfinding grid
     */
    public PathfindingGrid getGrid() {
        return grid;
    }
    
    /**
     * Gets the A* pathfinder for advanced usage.
     *
     * @return the A* pathfinder
     */
    public AStarPathfinder getPathfinder() {
        return pathfinder;
    }
    
    /**
     * Gets statistics about the pathfinding grid.
     *
     * @return a string containing grid statistics
     */
    public String getGridStatistics() {
        int totalCells = grid.getGridWidth() * grid.getGridHeight();
        int walkableCells = 0;
        
        for (int x = 0; x < grid.getGridWidth(); x++) {
            for (int y = 0; y < grid.getGridHeight(); y++) {
                PathNode node = grid.getNode(x, y);
                if (node != null && node.walkable) {
                    walkableCells++;
                }
            }
        }
        
        int blockedCells = totalCells - walkableCells;
        float blockedPercentage = (blockedCells * 100.0f) / totalCells;
        
        return String.format("Pathfinding Grid: %dx%d cells, %d walkable, %d blocked (%.1f%%)",
                           grid.getGridWidth(), grid.getGridHeight(), 
                           walkableCells, blockedCells, blockedPercentage);
    }
}