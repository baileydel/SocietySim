package com.example.societysim.objects;

import com.example.societysim.buildings.Building;
import com.example.societysim.engine.ITickable;
import com.example.societysim.items.Cobblestone;
import com.example.societysim.items.ItemStack;
import com.example.societysim.entity.Entity;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a stone in the game world that can be mined for cobblestone.
 * Stones have different sizes which affect how much cobblestone they yield.
 */
public class Stone extends Building implements ITickable {
    // Stone sizes
    public enum Size {
        SMALL,
        MEDIUM,
        LARGE,
        BOULDER
    }
    
    // Stone appearance colors
    private static final Vector4f STONE_COLOR = new Vector4f(0.6f, 0.6f, 0.6f, 1.0f);         // Gray
    private static final Vector4f SMALL_HIGHLIGHT = new Vector4f(0.7f, 0.7f, 0.7f, 1.0f);     // Light gray
    private static final Vector4f LARGE_SHADOW = new Vector4f(0.4f, 0.4f, 0.4f, 1.0f);        // Dark gray
    private static final Vector4f SELECTED_COLOR = new Vector4f(0.7f, 0.7f, 0.8f, 1.0f);      // Blue-ish
    
    // Properties
    private Size size;
    private int health;
    private int maxHealth;
    private boolean harvestable = true;
    
    private static final int HARVEST_COOLDOWN_TIME = 100; // Ticks before stone can be mined again
    
    private final Random random = new Random();
    
    /**
     * Creates a new stone.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param size the stone size
     */
    public Stone(double x, double y, Size size) {
        super("Stone", x, y, getWidthForSize(size), getHeightForSize(size));
        this.size = size;
        initializeForSize();
        setColor(STONE_COLOR);
    }
    
    /**
     * Creates a new random-sized stone.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public Stone(double x, double y) {
        this(x, y, getRandomSize());
    }
    
    /**
     * Generates a random stone size.
     *
     * @return a random stone size
     */
    private static Size getRandomSize() {
        Random r = new Random();
        float roll = r.nextFloat();
        
        if (roll < 0.4f) {
            return Size.SMALL;
        } else if (roll < 0.7f) {
            return Size.MEDIUM;
        } else if (roll < 0.9f) {
            return Size.LARGE;
        } else {
            return Size.BOULDER;
        }
    }
    
    /**
     * Initializes stone properties based on size.
     */
    private void initializeForSize() {
        switch (size) {
            case SMALL:
                maxHealth = 20;
                break;
            case MEDIUM:
                maxHealth = 50;
                break;
            case LARGE:
                maxHealth = 100;
                break;
            case BOULDER:
                maxHealth = 200;
                break;
        }
        // Set initial health to max
        health = maxHealth;
    }
    
    /**
     * Gets the appropriate width for each stone size.
     *
     * @param size the stone size
     * @return the width for the size
     */
    private static float getWidthForSize(Size size) {
        switch (size) {
            case SMALL: return 15.0f;
            case MEDIUM: return 25.0f;
            case LARGE: return 40.0f;
            case BOULDER: return 60.0f;
            default: return 15.0f;
        }
    }
    
    /**
     * Gets the appropriate height for each stone size.
     *
     * @param size the stone size
     * @return the height for the size
     */
    private static float getHeightForSize(Size size) {
        switch (size) {
            case SMALL: return 12.0f;
            case MEDIUM: return 20.0f;
            case LARGE: return 32.0f;
            case BOULDER: return 48.0f;
            default: return 12.0f;
        }
    }
    
    @Override
    public void tick() {

    }
    
    /**
     * Mines the stone, yielding cobblestone based on the stone's size.
     *
     * @param entity the entity mining the stone
     * @return list of item stacks mined
     */
    public List<ItemStack> mine(Entity entity) {
        List<ItemStack> mined = new ArrayList<>();
        
        // Check if stone is minable and not on cooldown
        if (!harvestable) {
            return mined;
        }
        

        
        // Reduce health from mining
        health -= 10;
        
        // Get cobblestone based on size
        int cobblestoneAmount = getCobblestoneAmount();
        if (cobblestoneAmount > 0) {
            mined.add(new ItemStack(new Cobblestone(), cobblestoneAmount));
        }
        
        // Check if stone should be depleted (if health <= 0)
        if (health <= 0) {
            harvestable = false;
            // Stone depletion logic would go here
            // This could involve removing the stone from the game world
        }
        
        return mined;
    }
    
    /**
     * Gets the amount of cobblestone to yield based on stone size.
     *
     * @return the amount of cobblestone
     */
    private int getCobblestoneAmount() {
        switch (size) {
            case SMALL: 
                return 1 + random.nextInt(2); // 1-2 cobblestone
            case MEDIUM: 
                return 2 + random.nextInt(3); // 2-4 cobblestone
            case LARGE: 
                return 4 + random.nextInt(3); // 4-6 cobblestone
            case BOULDER: 
                return 6 + random.nextInt(5); // 6-10 cobblestone
            default: 
                return 1;
        }
    }
    
    @Override
    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);
        
        // Add stone information
        tooltip.addLine("Stone (" + size.toString() + ")");
        tooltip.addLine(String.format("Health: %d/%d", health, maxHealth));
        
        if (!harvestable) {
            tooltip.addLine("Depleted");
        }
        else {
            switch (size) {
                case SMALL:
                    tooltip.addLine("Small stone (minimal yield)");
                    break;
                case MEDIUM:
                    tooltip.addLine("Medium stone (decent yield)");
                    break;
                case LARGE:
                    tooltip.addLine("Large stone (good yield)");
                    break;
                case BOULDER:
                    tooltip.addLine("Boulder (excellent yield)");
                    break;
            }
        }
        
        return tooltip;
    }
    
    /**
     * Gets the vertices for rendering this stone.
     * Overridden to provide a more stone-like appearance.
     *
     * @return a list of vertices for rendering the stone
     */
    @Override
    public List<Vector2f> getVertices() {
        List<Vector2f> vertices = new ArrayList<>();
        
        float x = getX();
        float y = getY();
        float width = getWidth();
        float height = getHeight();
        
        // For actual implementation, a more complex shape could be used
        // to represent the stone's rugged surface
        // For now, we'll use a simple rectangle
        
        vertices.add(new Vector2f(x, y));                   // Top-left
        vertices.add(new Vector2f(x + width, y));           // Top-right
        vertices.add(new Vector2f(x + width, y + height));  // Bottom-right
        vertices.add(new Vector2f(x, y + height));          // Bottom-left
        
        return vertices;
    }
    
    // Getters and setters
    
    public Size getSize() {
        return size;
    }
    
    public int getHealth() {
        return health;
    }
    
    public int getMaxHealth() {
        return maxHealth;
    }
    
    public boolean isHarvestable() {
        return harvestable;
    }
    
    /**
     * Gets the color for this stone, which can vary by size.
     * 
     * @param isSelected whether the stone is selected
     * @return the color as a Vector4f
     */
    public Vector4f getStoneColor(boolean isSelected) {
        if (isSelected) {
            return SELECTED_COLOR;
        }
        
        switch (size) {
            case SMALL:
                return SMALL_HIGHLIGHT; // Lighter color for small stones
            case BOULDER:
                return LARGE_SHADOW;    // Darker color for boulders
            default:
                return STONE_COLOR;     // Default color for medium/large
        }
    }
}