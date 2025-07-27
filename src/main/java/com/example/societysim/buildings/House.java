package com.example.societysim.buildings;

import com.example.societysim.objects.Wall;
import com.example.societysim.world.GameWorld;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * House building that extends Building and automatically generates walls around it with an entry point.
 * The house creates a perimeter of walls with a single entry point for access.
 */
public class House extends Building {
    
    // House-specific properties
    private static final Vector4f HOUSE_COLOR = new Vector4f(0.8f, 0.6f, 0.4f, 1.0f); // Light brown
    private static final Vector4f HOUSE_BORDER_COLOR = new Vector4f(0.4f, 0.2f, 0.1f, 1.0f); // Dark brown
    private static final float WALL_THICKNESS = 3.0f;
    private static final float ENTRY_WIDTH = 15.0f; // Width of the entry point
    
    // Wall management
    private List<Wall> houseWalls = new ArrayList<>();
    private GameWorld gameWorld;
    private EntryDirection entryDirection = EntryDirection.SOUTH; // Default entry on the south side
    
    /**
     * Defines which side of the house has the entry point.
     */
    public enum EntryDirection {
        NORTH, SOUTH, EAST, WEST
    }
    
    /**
     * Creates a new house with default entry direction (south).
     *
     * @param name the house name
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     */
    public House(String name, double x, double y, double width, double height) {
        this(name, x, y, width, height, EntryDirection.SOUTH);
    }
    
    /**
     * Creates a new house with specified entry direction.
     *
     * @param name the house name
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param entryDirection the side where the entry point should be located
     */
    public House(String name, double x, double y, double width, double height, EntryDirection entryDirection) {
        super(name, x, y, width, height);
        this.entryDirection = entryDirection;
        
        // Set house-specific colors
        setColor(HOUSE_COLOR);
        setBorderColor(HOUSE_BORDER_COLOR);
        
        // Generate walls around the house (done later when gameWorld is set)
    }
    
    /**
     * Sets the game world and generates the walls around the house.
     * This method should be called after the house is created and the game world is available.
     *
     * @param gameWorld the game world where walls will be added
     */
    public void setGameWorld(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        generateWalls();
    }
    
    /**
     * Generates walls around the house perimeter with an entry point.
     */
    private void generateWalls() {
        if (gameWorld == null) {
            return; // Cannot generate walls without game world
        }
        
        // Clear any existing walls
        clearWalls();
        
        float houseX = getX();
        float houseY = getY();
        float houseWidth = getWidth();
        float houseHeight = getHeight();
        
        // Calculate wall positions (slightly outside the house)
        float wallOffset = 2.0f;
        float outerX = houseX - wallOffset;
        float outerY = houseY - wallOffset;
        float outerWidth = houseWidth + 2 * wallOffset;
        float outerHeight = houseHeight + 2 * wallOffset;
        
        // Generate walls for each side
        generateNorthWall(outerX, outerY + outerHeight, outerWidth);
        generateSouthWall(outerX, outerY - WALL_THICKNESS, outerWidth);
        generateEastWall(outerX + outerWidth, outerY, outerHeight);
        generateWestWall(outerX - WALL_THICKNESS, outerY, outerHeight);
    }
    
    /**
     * Generates the north wall (top side).
     */
    private void generateNorthWall(float startX, float startY, float totalWidth) {
        if (entryDirection == EntryDirection.NORTH) {
            // Create wall with entry point in the middle
            float entryStart = startX + (totalWidth - ENTRY_WIDTH) / 2;
            
            // Left segment
            if (entryStart > startX) {
                Wall leftWall = new Wall(startX, startY, entryStart - startX, WALL_THICKNESS);
                addWall(leftWall);
            }
            
            // Right segment
            float entryEnd = entryStart + ENTRY_WIDTH;
            if (entryEnd < startX + totalWidth) {
                Wall rightWall = new Wall(entryEnd, startY, startX + totalWidth - entryEnd, WALL_THICKNESS);
                addWall(rightWall);
            }
        } else {
            // Solid wall
            Wall wall = new Wall(startX, startY, totalWidth, WALL_THICKNESS);
            addWall(wall);
        }
    }
    
    /**
     * Generates the south wall (bottom side).
     */
    private void generateSouthWall(float startX, float startY, float totalWidth) {
        if (entryDirection == EntryDirection.SOUTH) {
            // Create wall with entry point in the middle
            float entryStart = startX + (totalWidth - ENTRY_WIDTH) / 2;
            
            // Left segment
            if (entryStart > startX) {
                Wall leftWall = new Wall(startX, startY, entryStart - startX, WALL_THICKNESS);
                addWall(leftWall);
            }
            
            // Right segment
            float entryEnd = entryStart + ENTRY_WIDTH;
            if (entryEnd < startX + totalWidth) {
                Wall rightWall = new Wall(entryEnd, startY, startX + totalWidth - entryEnd, WALL_THICKNESS);
                addWall(rightWall);
            }
        } else {
            // Solid wall
            Wall wall = new Wall(startX, startY, totalWidth, WALL_THICKNESS);
            addWall(wall);
        }
    }
    
    /**
     * Generates the east wall (right side).
     */
    private void generateEastWall(float startX, float startY, float totalHeight) {
        if (entryDirection == EntryDirection.EAST) {
            // Create wall with entry point in the middle
            float entryStart = startY + (totalHeight - ENTRY_WIDTH) / 2;
            
            // Bottom segment
            if (entryStart > startY) {
                Wall bottomWall = new Wall(startX, startY, WALL_THICKNESS, entryStart - startY);
                addWall(bottomWall);
            }
            
            // Top segment
            float entryEnd = entryStart + ENTRY_WIDTH;
            if (entryEnd < startY + totalHeight) {
                Wall topWall = new Wall(startX, entryEnd, WALL_THICKNESS, startY + totalHeight - entryEnd);
                addWall(topWall);
            }
        } else {
            // Solid wall
            Wall wall = new Wall(startX, startY, WALL_THICKNESS, totalHeight);
            addWall(wall);
        }
    }
    
    /**
     * Generates the west wall (left side).
     */
    private void generateWestWall(float startX, float startY, float totalHeight) {
        if (entryDirection == EntryDirection.WEST) {
            // Create wall with entry point in the middle
            float entryStart = startY + (totalHeight - ENTRY_WIDTH) / 2;
            
            // Bottom segment
            if (entryStart > startY) {
                Wall bottomWall = new Wall(startX, startY, WALL_THICKNESS, entryStart - startY);
                addWall(bottomWall);
            }
            
            // Top segment
            float entryEnd = entryStart + ENTRY_WIDTH;
            if (entryEnd < startY + totalHeight) {
                Wall topWall = new Wall(startX, entryEnd, WALL_THICKNESS, startY + totalHeight - entryEnd);
                addWall(topWall);
            }
        } else {
            // Solid wall
            Wall wall = new Wall(startX, startY, WALL_THICKNESS, totalHeight);
            addWall(wall);
        }
    }
    
    /**
     * Adds a wall to both the house's wall list and the game world.
     */
    private void addWall(Wall wall) {
        houseWalls.add(wall);
        if (gameWorld != null) {
            gameWorld.addWall(wall);
        }
    }
    
    /**
     * Clears all walls associated with this house from the game world.
     */
    private void clearWalls() {
        if (gameWorld != null) {
            for (Wall wall : houseWalls) {
                gameWorld.removeWall(wall);
            }
        }
        houseWalls.clear();
    }
    
    /**
     * Changes the entry direction and regenerates walls.
     *
     * @param newDirection the new entry direction
     */
    public void setEntryDirection(EntryDirection newDirection) {
        this.entryDirection = newDirection;
        generateWalls(); // Regenerate walls with new entry direction
    }
    
    /**
     * Gets the current entry direction.
     *
     * @return the entry direction
     */
    public EntryDirection getEntryDirection() {
        return entryDirection;
    }
    
    /**
     * Gets all walls associated with this house.
     *
     * @return a list of house walls
     */
    public List<Wall> getHouseWalls() {
        return new ArrayList<>(houseWalls);
    }
    
    /**
     * Cleanup method to remove all walls when the house is destroyed.
     */
    public void cleanup() {
        clearWalls();
    }
    
    @Override
    public String toString() {
        return String.format("House[%s, pos=(%.1f,%.1f), size=(%.1fx%.1f), entry=%s, walls=%d]", 
                getName(), getX(), getY(), getWidth(), getHeight(), entryDirection, houseWalls.size());
    }
}