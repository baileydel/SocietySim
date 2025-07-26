package com.example.societysim.pathfinding;

import com.example.societysim.world.GameWorld;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Grid-based representation of the world for pathfinding.
 * Divides the world into discrete cells and tracks which cells are walkable.
 */
public class PathfindingGrid {
    private final int gridWidth;
    private final int gridHeight;
    private final float cellSize;
    private final float worldOffsetX;
    private final float worldOffsetY;
    private final PathNode[][] grid;
    private final GameWorld gameWorld;
    
    // Movement directions (4-directional for simplicity)
    private static final int[][] DIRECTIONS = {
        {0, 1},   // North
        {1, 0},   // East
        {0, -1},  // South
        {-1, 0}   // West
    };
    
    /**
     * Creates a new pathfinding grid.
     *
     * @param gameWorld the game world to analyze
     * @param worldWidth the width of the world area to cover
     * @param worldHeight the height of the world area to cover
     * @param cellSize the size of each grid cell
     * @param worldOffsetX the world x-offset for the grid
     * @param worldOffsetY the world y-offset for the grid
     */
    public PathfindingGrid(GameWorld gameWorld, float worldWidth, float worldHeight, 
                          float cellSize, float worldOffsetX, float worldOffsetY) {
        this.gameWorld = gameWorld;
        this.cellSize = cellSize;
        this.worldOffsetX = worldOffsetX;
        this.worldOffsetY = worldOffsetY;
        this.gridWidth = (int) Math.ceil(worldWidth / cellSize);
        this.gridHeight = (int) Math.ceil(worldHeight / cellSize);
        
        // Initialize grid
        this.grid = new PathNode[gridWidth][gridHeight];
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                grid[x][y] = new PathNode(x, y);
            }
        }
        
        // Update walkability based on current world state
        updateWalkability();
    }
    
    /**
     * Updates the walkability of grid cells based on current world obstacles.
     * Should be called when walls or other obstacles are added/removed.
     */
    public void updateWalkability() {
        // Reset all nodes to walkable
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                grid[x][y].walkable = true;
                grid[x][y].reset();
            }
        }
        
        // Mark cells occupied by walls as non-walkable
        gameWorld.getWalls().forEach(wall -> {
            markAreaAsNonWalkable(wall.getX(), wall.getY(), wall.getWidth(), wall.getHeight());
        });
        
        // Buildings are now walkable - villagers can enter houses, villages, etc.
        // Only walls block movement
    }
    
    /**
     * Marks a rectangular area as non-walkable.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @param width the width of the area
     * @param height the height of the area
     */
    private void markAreaAsNonWalkable(float worldX, float worldY, float width, float height) {
        int startX = worldToGridX(worldX);
        int startY = worldToGridY(worldY);
        int endX = worldToGridX(worldX + width);
        int endY = worldToGridY(worldY + height);
        
        // Clamp to grid bounds
        startX = Math.max(0, startX);
        startY = Math.max(0, startY);
        endX = Math.min(gridWidth - 1, endX);
        endY = Math.min(gridHeight - 1, endY);
        
        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                grid[x][y].walkable = false;
            }
        }
    }
    
    /**
     * Converts world coordinates to grid coordinates.
     *
     * @param worldX the world x-coordinate
     * @return the grid x-coordinate
     */
    public int worldToGridX(float worldX) {
        return (int) ((worldX - worldOffsetX) / cellSize);
    }
    
    /**
     * Converts world coordinates to grid coordinates.
     *
     * @param worldY the world y-coordinate
     * @return the grid y-coordinate
     */
    public int worldToGridY(float worldY) {
        return (int) ((worldY - worldOffsetY) / cellSize);
    }
    
    /**
     * Converts grid coordinates to world coordinates (center of cell).
     *
     * @param gridX the grid x-coordinate
     * @return the world x-coordinate
     */
    public float gridToWorldX(int gridX) {
        return worldOffsetX + (gridX + 0.5f) * cellSize;
    }
    
    /**
     * Converts grid coordinates to world coordinates (center of cell).
     *
     * @param gridY the grid y-coordinate
     * @return the world y-coordinate
     */
    public float gridToWorldY(int gridY) {
        return worldOffsetY + (gridY + 0.5f) * cellSize;
    }
    
    /**
     * Gets a node at the specified grid coordinates.
     *
     * @param gridX the grid x-coordinate
     * @param gridY the grid y-coordinate
     * @return the node, or null if coordinates are out of bounds
     */
    public PathNode getNode(int gridX, int gridY) {
        if (gridX < 0 || gridX >= gridWidth || gridY < 0 || gridY >= gridHeight) {
            return null;
        }
        return grid[gridX][gridY];
    }
    
    /**
     * Gets the neighbors of a node.
     *
     * @param node the node
     * @return list of walkable neighbor nodes
     */
    public List<PathNode> getNeighbors(PathNode node) {
        List<PathNode> neighbors = new ArrayList<>();
        
        for (int[] direction : DIRECTIONS) {
            int neighborX = node.x + direction[0];
            int neighborY = node.y + direction[1];
            
            PathNode neighbor = getNode(neighborX, neighborY);
            if (neighbor != null && neighbor.walkable) {
                neighbors.add(neighbor);
            }
        }
        
        return neighbors;
    }
    

    /**
     * Finds the nearest walkable node to the given world coordinates.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @param maxSearchRadius the maximum search radius in grid cells
     * @return the nearest walkable node, or null if none found
     */
    public PathNode findNearestWalkableNode(float worldX, float worldY, int maxSearchRadius) {
        int centerX = worldToGridX(worldX);
        int centerY = worldToGridY(worldY);
        
        // Check the center first
        PathNode centerNode = getNode(centerX, centerY);
        if (centerNode != null && centerNode.walkable) {
            return centerNode;
        }
        
        // Search in expanding rings
        for (int radius = 1; radius <= maxSearchRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    // Only check nodes on the ring (not inside)
                    if (Math.abs(dx) != radius && Math.abs(dy) != radius) {
                        continue;
                    }
                    
                    PathNode node = getNode(centerX + dx, centerY + dy);
                    if (node != null && node.walkable) {
                        return node;
                    }
                }
            }
        }
        
        return null; // No walkable node found
    }
    
    /**
     * Checks if the given grid coordinates are valid (within grid bounds).
     *
     * @param gridX the grid x-coordinate
     * @param gridY the grid y-coordinate
     * @return true if the coordinates are valid
     */
    public boolean isValidGridCoordinate(int gridX, int gridY) {
        return gridX >= 0 && gridX < gridWidth && gridY >= 0 && gridY < gridHeight;
    }
    
    /**
     * Checks if a world position is walkable.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return true if the position is walkable
     */
    public boolean isWalkable(float worldX, float worldY) {
        int gridX = worldToGridX(worldX);
        int gridY = worldToGridY(worldY);

        if (!isValidGridCoordinate(gridX, gridY)) {
            return false; // Out of bounds positions are not walkable
        }

        PathNode node = getNode(gridX, gridY);
        return node != null && node.walkable;
    }
    
    // Getters
    public int getGridWidth() { return gridWidth; }
    public int getGridHeight() { return gridHeight; }
    public float getCellSize() { return cellSize; }
    public float getWorldOffsetX() { return worldOffsetX; }
    public float getWorldOffsetY() { return worldOffsetY; }
}