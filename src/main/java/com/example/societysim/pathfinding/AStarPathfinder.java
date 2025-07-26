package com.example.societysim.pathfinding;

import org.joml.Vector2f;

import java.util.*;

/**
 * A* pathfinding algorithm implementation.
 * Finds the shortest path between two points while avoiding obstacles.
 */
public class AStarPathfinder {
    private final PathfindingGrid grid;
    
    public AStarPathfinder(PathfindingGrid grid) {
        this.grid = grid;
    }
    
    /**
     * Finds a path from start to end using A* algorithm.
     *
     * @param startX start world x-coordinate
     * @param startY start world y-coordinate
     * @param endX end world x-coordinate
     * @param endY end world y-coordinate
     * @return list of world coordinates representing the path, or empty list if no path found
     */
    public List<Vector2f> findPath(float startX, float startY, float endX, float endY) {
        // Convert world coordinates to grid coordinates
        int startGridX = grid.worldToGridX(startX);
        int startGridY = grid.worldToGridY(startY);
        int endGridX = grid.worldToGridX(endX);
        int endGridY = grid.worldToGridY(endY);
        
        return findPath(startGridX, startGridY, endGridX, endGridY);
    }
    
    /**
     * Finds a path from start to end using A* algorithm with grid coordinates.
     *
     * @param startGridX start grid x-coordinate
     * @param startGridY start grid y-coordinate
     * @param endGridX end grid x-coordinate
     * @param endGridY end grid y-coordinate
     * @return list of world coordinates representing the path, or empty list if no path found
     */
    public List<Vector2f> findPath(int startGridX, int startGridY, int endGridX, int endGridY) {
        // Check if coordinates are within grid bounds
        if (!grid.isValidGridCoordinate(startGridX, startGridY) || 
            !grid.isValidGridCoordinate(endGridX, endGridY)) {
            System.out.println("A* pathfinding: Invalid grid coordinates - start(" + startGridX + "," + startGridY + 
                             ") end(" + endGridX + "," + endGridY + ") grid bounds(" + 
                             grid.getGridWidth() + "x" + grid.getGridHeight() + ")");
            return new ArrayList<>();
        }
        
        PathNode startNode = grid.getNode(startGridX, startGridY);
        PathNode endNode = grid.getNode(endGridX, endGridY);
        
        // Check if start and end nodes are valid
        if (startNode == null || endNode == null) {
            System.out.println("A* pathfinding: Null nodes - start: " + (startNode != null) + ", end: " + (endNode != null));
            return new ArrayList<>(); // Invalid coordinates
        }
        
        // If start is not walkable, try to find a nearby walkable node
        if (!startNode.walkable) {
            PathNode originalStart = startNode;
            startNode = grid.findNearestWalkableNode(
                grid.gridToWorldX(startGridX), 
                grid.gridToWorldY(startGridY), 
                5
            );
            if (startNode == null) {
                System.out.println("A* pathfinding: No walkable start node found near (" + 
                                 grid.gridToWorldX(originalStart.x) + "," + grid.gridToWorldY(originalStart.y) + ")");
                return new ArrayList<>(); // No walkable start found
            }
            System.out.println("A* pathfinding: Using alternative start node at (" + 
                             grid.gridToWorldX(startNode.x) + "," + grid.gridToWorldY(startNode.y) + ")");
        }
        
        // If end is not walkable, try to find a nearby walkable node
        if (!endNode.walkable) {
            PathNode originalEnd = endNode;
            endNode = grid.findNearestWalkableNode(
                grid.gridToWorldX(endGridX), 
                grid.gridToWorldY(endGridY), 
                5
            );
            if (endNode == null) {
                System.out.println("A* pathfinding: No walkable end node found near (" + 
                                 grid.gridToWorldX(originalEnd.x) + "," + grid.gridToWorldY(originalEnd.y) + ")");
                return new ArrayList<>(); // No walkable end found
            }
            System.out.println("A* pathfinding: Using alternative end node at (" + 
                             grid.gridToWorldX(endNode.x) + "," + grid.gridToWorldY(endNode.y) + ")");
        }
        
        // If start and end are the same, return empty path
        if (startNode.equals(endNode)) {
            System.out.println("A* pathfinding: Start and end nodes are the same");
            return new ArrayList<>();
        }
        
        return findPathAStar(startNode, endNode);
    }
    
    /**
     * Core A* algorithm implementation.
     *
     * @param startNode the start node
     * @param endNode the end node
     * @return list of world coordinates representing the path
     */
    private List<Vector2f> findPathAStar(PathNode startNode, PathNode endNode) {
        // Priority queue for open set (nodes to be evaluated)
        PriorityQueue<PathNode> openSet = new PriorityQueue<>(Comparator.comparing(PathNode::getFCost));
        Set<PathNode> openSetHash = new HashSet<>(); // For fast lookup
        Set<PathNode> closedSet = new HashSet<>(); // Nodes already evaluated
        
        // Reset all nodes for this search
        resetAllNodes();
        
        // Initialize start node
        startNode.gCost = 0;
        startNode.hCost = startNode.getDistanceTo(endNode);
        openSet.add(startNode);
        openSetHash.add(startNode);
        
        while (!openSet.isEmpty()) {
            // Get node with lowest F cost
            PathNode currentNode = openSet.poll();
            openSetHash.remove(currentNode);
            closedSet.add(currentNode);
            
            // Check if we reached the target
            if (currentNode.equals(endNode)) {
                return reconstructPath(startNode, endNode);
            }
            
            // Examine neighbors
            for (PathNode neighbor : grid.getNeighbors(currentNode)) {
                if (closedSet.contains(neighbor)) {
                    continue; // Already evaluated
                }
                
                // Calculate tentative G cost
                float tentativeGCost = currentNode.gCost + currentNode.getDistanceTo(neighbor);
                
                // Check if this path to neighbor is better
                if (!openSetHash.contains(neighbor)) {
                    // New node
                    neighbor.gCost = tentativeGCost;
                    neighbor.hCost = neighbor.getDistanceTo(endNode);
                    neighbor.parent = currentNode;
                    openSet.add(neighbor);
                    openSetHash.add(neighbor);
                } else if (tentativeGCost < neighbor.gCost) {
                    // Better path found
                    neighbor.gCost = tentativeGCost;
                    neighbor.parent = currentNode;
                    // Note: We don't need to re-add to priority queue as F cost only got better
                }
            }
        }
        
        // No path found
        return new ArrayList<>();
    }
    
    /**
     * Reconstructs the path from start to end by following parent references.
     *
     * @param startNode the start node
     * @param endNode the end node
     * @return list of world coordinates representing the path
     */
    private List<Vector2f> reconstructPath(PathNode startNode, PathNode endNode) {
        List<Vector2f> path = new ArrayList<>();
        PathNode currentNode = endNode;
        
        // Follow parent references back to start
        while (currentNode != null && !currentNode.equals(startNode)) {
            float worldX = grid.gridToWorldX(currentNode.x);
            float worldY = grid.gridToWorldY(currentNode.y);
            path.add(new Vector2f(worldX, worldY));
            currentNode = currentNode.parent;
        }
        
        // Reverse path to go from start to end
        Collections.reverse(path);
        
        // Smooth the path by removing unnecessary waypoints
        return smoothPath(path);
    }
    
    /**
     * Smooths the path by removing unnecessary intermediate waypoints.
     * Uses line-of-sight checking to skip waypoints when possible.
     *
     * @param path the original path
     * @return the smoothed path
     */
    private List<Vector2f> smoothPath(List<Vector2f> path) {
        if (path.size() <= 2) {
            return path; // Nothing to smooth
        }
        
        List<Vector2f> smoothedPath = new ArrayList<>();
        smoothedPath.add(path.get(0)); // Always include start
        
        int currentIndex = 0;
        while (currentIndex < path.size() - 1) {
            int farthestReachable = currentIndex + 1;
            
            // Find the farthest reachable waypoint from current position
            for (int i = currentIndex + 2; i < path.size(); i++) {
                if (hasLineOfSight(path.get(currentIndex), path.get(i))) {
                    farthestReachable = i;
                } else {
                    break; // No line of sight, stop searching
                }
            }
            
            // Add the farthest reachable waypoint
            if (farthestReachable < path.size()) {
                smoothedPath.add(path.get(farthestReachable));
            }
            currentIndex = farthestReachable;
        }
        
        return smoothedPath;
    }
    
    /**
     * Checks if there's a clear line of sight between two points.
     * Uses simple grid traversal to check for obstacles.
     *
     * @param from start point
     * @param to end point
     * @return true if there's a clear line of sight
     */
    private boolean hasLineOfSight(Vector2f from, Vector2f to) {
        int x0 = grid.worldToGridX(from.x);
        int y0 = grid.worldToGridY(from.y);
        int x1 = grid.worldToGridX(to.x);
        int y1 = grid.worldToGridY(to.y);
        
        // Bresenham's line algorithm to check each grid cell along the line
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int x = x0;
        int y = y0;
        int xInc = x1 > x0 ? 1 : -1;
        int yInc = y1 > y0 ? 1 : -1;
        int error = dx - dy;
        
        dx *= 2;
        dy *= 2;
        
        while (true) {
            PathNode node = grid.getNode(x, y);
            if (node == null || !node.walkable) {
                return false; // Obstacle found
            }
            
            if (x == x1 && y == y1) {
                break; // Reached end
            }
            
            if (error > 0) {
                x += xInc;
                error -= dy;
            } else {
                y += yInc;
                error += dx;
            }
        }
        
        return true; // Clear line of sight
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
        return hasLineOfSight(new Vector2f(startX, startY), new Vector2f(endX, endY));
    }
    
    /**
     * Resets all nodes in the grid for a new search.
     */
    private void resetAllNodes() {
        for (int x = 0; x < grid.getGridWidth(); x++) {
            for (int y = 0; y < grid.getGridHeight(); y++) {
                PathNode node = grid.getNode(x, y);
                if (node != null) {
                    node.reset();
                }
            }
        }
    }

}