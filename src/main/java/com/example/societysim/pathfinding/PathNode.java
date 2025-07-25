package com.example.societysim.pathfinding;

/**
 * Represents a node in the pathfinding grid for A* algorithm.
 * Each node contains position, costs, and parent reference for path reconstruction.
 */
public class PathNode {
    public final int x, y;
    public float gCost; // Distance from start node
    public float hCost; // Heuristic distance to target node
    public PathNode parent; // Parent node for path reconstruction
    public boolean walkable; // Whether this node can be traversed
    
    public PathNode(int x, int y) {
        this.x = x;
        this.y = y;
        this.walkable = true;
        this.gCost = 0;
        this.hCost = 0;
        this.parent = null;
    }
    
    /**
     * Gets the total cost (F cost) for this node.
     * F = G + H (movement cost + heuristic cost)
     *
     * @return the total cost
     */
    public float getFCost() {
        return gCost + hCost;
    }
    
    /**
     * Calculates the distance to another node using Manhattan distance.
     * This is appropriate for grid-based movement with 4-directional movement.
     *
     * @param other the other node
     * @return the Manhattan distance
     */
    public float getDistanceTo(PathNode other) {
        int distX = Math.abs(x - other.x);
        int distY = Math.abs(y - other.y);
        return distX + distY;
    }
    
    /**
     * Calculates the distance to another node using Euclidean distance.
     * This is more accurate for 8-directional movement but more expensive to compute.
     *
     * @param other the other node
     * @return the Euclidean distance
     */
    public float getEuclideanDistanceTo(PathNode other) {
        int distX = x - other.x;
        int distY = y - other.y;
        return (float) Math.sqrt(distX * distX + distY * distY);
    }
    
    /**
     * Resets this node for a new pathfinding search.
     */
    public void reset() {
        gCost = 0;
        hCost = 0;
        parent = null;
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PathNode pathNode = (PathNode) obj;
        return x == pathNode.x && y == pathNode.y;
    }
    
    @Override
    public int hashCode() {
        return x * 1000 + y; // Simple hash for grid coordinates
    }
    
    @Override
    public String toString() {
        return String.format("PathNode[%d,%d] walkable=%s gCost=%.1f hCost=%.1f", 
                           x, y, walkable, gCost, hCost);
    }
}