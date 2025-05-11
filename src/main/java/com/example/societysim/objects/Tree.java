package com.example.societysim.objects;

import com.example.societysim.buildings.Building;
import com.example.societysim.engine.ITickable;
import com.example.societysim.items.Apple;
import com.example.societysim.items.ItemStack;
import com.example.societysim.items.Stick;
import com.example.societysim.items.Wood;
import com.example.societysim.entity.Entity;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a tree in the game world that can be harvested for wood, apples, and sticks.
 * Trees grow over time and can be in different growth stages.
 */
public class Tree extends Building implements ITickable {
    // Growth stages
    public enum GrowthStage {
        SAPLING,
        YOUNG,
        MATURE,
        OLD
    }
    
    // Tree appearance colors
    private static final Vector4f SAPLING_COLOR = new Vector4f(0.5f, 0.8f, 0.2f, 1.0f);  // Light green
    private static final Vector4f YOUNG_COLOR = new Vector4f(0.2f, 0.6f, 0.1f, 1.0f);    // Medium green
    private static final Vector4f MATURE_COLOR = new Vector4f(0.1f, 0.5f, 0.0f, 1.0f);   // Dark green
    private static final Vector4f OLD_COLOR = new Vector4f(0.15f, 0.4f, 0.05f, 1.0f);    // Darker green
    private static final Vector4f TRUNK_COLOR = new Vector4f(0.55f, 0.27f, 0.07f, 1.0f); // Brown
    
    // Properties
    private GrowthStage growthStage;
    private int age = 0;
    private int health;
    private int maxHealth;
    private boolean harvestable;
    private int fruitGrowthProgress = 0;
    private int fruitCount = 0;
    private static final int MAX_FRUITS = 5;
    private static final int FRUIT_GROWTH_TIME = 1200; // Ticks to grow a fruit
    private static final int GROWTH_TIME_SAPLING = 6000; // Ticks to grow from sapling to young
    private static final int GROWTH_TIME_YOUNG = 12000;  // Ticks to grow from young to mature
    private static final int GROWTH_TIME_MATURE = 24000; // Ticks to grow from mature to old
    
    private static final int HARVEST_COOLDOWN_TIME = 200; // Ticks before tree can be harvested again
    
    private final Random random = new Random();
    
    /**
     * Creates a new tree.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param stage the initial growth stage (default SAPLING)
     */
    public Tree(double x, double y, GrowthStage stage) {
        super("Tree", x, y, getWidthForStage(stage), getHeightForStage(stage));
        this.growthStage = stage;
        initializeForStage();
    }
    
    /**
     * Creates a new tree as a sapling.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     */
    public Tree(double x, double y) {
        this(x, y, GrowthStage.SAPLING);
    }
    
    /**
     * Initializes tree properties based on growth stage.
     */
    private void initializeForStage() {
        switch (growthStage) {
            case SAPLING:
                maxHealth = 20;
                harvestable = false;
                setColor(SAPLING_COLOR);
                break;
            case YOUNG:
                maxHealth = 50;
                harvestable = true;
                setColor(YOUNG_COLOR);
                break;
            case MATURE:
                maxHealth = 100;
                harvestable = true;
                setColor(MATURE_COLOR);
                break;
            case OLD:
                maxHealth = 80;
                harvestable = true;
                setColor(OLD_COLOR);
                break;
        }
        // Set initial health to max
        health = maxHealth;
    }
    
    /**
     * Gets the appropriate width for each growth stage.
     *
     * @param stage the growth stage
     * @return the width for the stage
     */
    private static float getWidthForStage(GrowthStage stage) {
        switch (stage) {
            case SAPLING: return 10.0f;
            case YOUNG: return 20.0f;
            case MATURE: return 40.0f;
            case OLD: return 50.0f;
            default: return 10.0f;
        }
    }
    
    /**
     * Gets the appropriate height for each growth stage.
     *
     * @param stage the growth stage
     * @return the height for the stage
     */
    private static float getHeightForStage(GrowthStage stage) {
        switch (stage) {
            case SAPLING: return 15.0f;
            case YOUNG: return 30.0f;
            case MATURE: return 60.0f;
            case OLD: return 70.0f;
            default: return 15.0f;
        }
    }

    @Override
    public void tick() {
        // Age the tree
        age++;

        // Grow tree to next stage if it's time
        checkGrowthStageProgress();

        // Grow fruits
        growFruits();
    }
    
    /**
     * Checks if it's time to advance to the next growth stage.
     */
    private void checkGrowthStageProgress() {
        switch (growthStage) {
            case SAPLING:
                if (age >= GROWTH_TIME_SAPLING) {
                    advanceToStage(GrowthStage.YOUNG);
                }
                break;
            case YOUNG:
                if (age >= GROWTH_TIME_YOUNG) {
                    advanceToStage(GrowthStage.MATURE);
                }
                break;
            case MATURE:
                if (age >= GROWTH_TIME_MATURE) {
                    advanceToStage(GrowthStage.OLD);
                }
                break;
            case OLD:
                // Old trees don't advance further but might eventually die
                break;
        }
    }
    
    /**
     * Advances tree to the next growth stage.
     *
     * @param newStage the new growth stage
     */
    private void advanceToStage(GrowthStage newStage) {
        this.growthStage = newStage;
        initializeForStage();
        
        // Update dimensions
        float newWidth = getWidthForStage(newStage);
        float newHeight = getHeightForStage(newStage);
        
        // Adjust dimensions while keeping the base of the tree in the same spot
        float oldHeight = getHeight();
        float oldWidth = getWidth();
        
        // Maintain the center-bottom position
        float newX = getX() - (newWidth - oldWidth) / 2;
        
        // Update position and size
        setBounds(newX, getY(), newWidth, newHeight);
    }
    
    /**
     * Sets new bounds for the tree.
     *
     * @param x the new x-coordinate
     * @param y the new y-coordinate
     * @param width the new width
     * @param height the new height
     */
    private void setBounds(float x, float y, float width, float height) {
        // This method would need to be implemented in Building class,
        // for now we'll just update the fields directly
        // Actual implementation would depend on how Building stores and
        // handles its dimensions
    }
    
    /**
     * Grows fruits on the tree over time.
     */
    private void growFruits() {
        // Only mature and old trees can grow fruits
        if (growthStage == GrowthStage.MATURE || growthStage == GrowthStage.OLD) {
            if (fruitCount < MAX_FRUITS) {
                fruitGrowthProgress++;
                
                if (fruitGrowthProgress >= FRUIT_GROWTH_TIME) {
                    fruitCount++;
                    fruitGrowthProgress = 0;
                }
            }
        }
    }
    
    /**
     * Harvests the tree, yielding wood, apples, and sticks based on
     * the tree's growth stage and random chance.
     *
     * @param entity the entity harvesting the tree
     * @return list of item stacks harvested
     */
    public List<ItemStack> harvest(Entity entity) {
        List<ItemStack> harvested = new ArrayList<>();

        // Check if tree is harvestable
        // Remove this check: harvestCooldown > 0
        if (!harvestable) {
            return harvested;
        }

        // Remove this line:
        // harvestCooldown = HARVEST_COOLDOWN_TIME;

        // Reduce health from harvesting
        health -= 10;

        // Get wood based on growth stage
        int woodAmount = getWoodAmount();
        if (woodAmount > 0) {
            harvested.add(new ItemStack(new Wood(), woodAmount));
        }

        // Get apples based on fruit count
        if (fruitCount > 0) {
            int applesToHarvest = Math.min(fruitCount, 2 + random.nextInt(fruitCount));
            harvested.add(new ItemStack(new Apple(), applesToHarvest));
            fruitCount -= applesToHarvest;
        }

        // Random chance for sticks
        int stickChance = getStickChance();
        if (random.nextInt(100) < stickChance) {
            int stickAmount = 1 + random.nextInt(3); // 1-3 sticks
            harvested.add(new ItemStack(new Stick(), stickAmount));
        }

        // Check if tree should die (if health <= 0)
        if (health <= 0) {
            // Tree dies logic would go here
            // This could involve removing the tree from the game world
        }

        return harvested;
    }
    
    /**
     * Gets the amount of wood to yield based on growth stage.
     *
     * @return the amount of wood
     */
    private int getWoodAmount() {
        switch (growthStage) {
            case SAPLING: return 0; // Saplings yield no wood
            case YOUNG: return 1 + random.nextInt(2); // 1-2 wood
            case MATURE: return 3 + random.nextInt(4); // 3-6 wood
            case OLD: return 5 + random.nextInt(5); // 5-9 wood
            default: return 0;
        }
    }
    
    /**
     * Gets the chance of yielding sticks based on growth stage.
     *
     * @return percentage chance (0-100) of yielding sticks
     */
    private int getStickChance() {
        switch (growthStage) {
            case SAPLING: return 80; // Saplings mostly yield sticks
            case YOUNG: return 60;
            case MATURE: return 40;
            case OLD: return 70; // Old trees have more brittle branches
            default: return 50;
        }
    }
    
    @Override
    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);
        
        // Add tree information
        tooltip.addLine("Tree (" + growthStage.toString() + ")");
        tooltip.addLine(String.format("Health: %d/%d", health, maxHealth));
        
        if (fruitCount > 0) {
            tooltip.addLine("Fruits: " + fruitCount);
        }

        
        switch (growthStage) {
            case SAPLING:
                tooltip.addLine("Too young to harvest");
                break;
            case YOUNG:
                tooltip.addLine("Young tree (small yield)");
                break;
            case MATURE:
                tooltip.addLine("Mature tree (good yield)");
                break;
            case OLD:
                tooltip.addLine("Old tree (may yield more wood)");
                break;
        }
        
        return tooltip;
    }
    
    /**
     * Gets the vertices for rendering this tree.
     * Overridden to provide a more tree-like appearance with a trunk and canopy.
     *
     * @return a list of vertices for rendering the tree
     */
    @Override
    public List<Vector2f> getVertices() {
        List<Vector2f> vertices = new ArrayList<>();
        
        float x = getX();
        float y = getY();
        float width = getWidth();
        float height = getHeight();
        
        // For actual implementation, a more complex shape could be used
        // to represent the tree's trunk and canopy
        // For now, we'll use a simple rectangle
        
        vertices.add(new Vector2f(x, y));                   // Top-left
        vertices.add(new Vector2f(x + width, y));           // Top-right
        vertices.add(new Vector2f(x + width, y + height));  // Bottom-right
        vertices.add(new Vector2f(x, y + height));          // Bottom-left
        
        return vertices;
    }
    
    // Getters and setters
    
    public GrowthStage getGrowthStage() {
        return growthStage;
    }
    
    public int getAge() {
        return age;
    }
    
    public int getHealth() {
        return health;
    }
    
    public int getMaxHealth() {
        return maxHealth;
    }

    public boolean isHarvestable() {
        // Remove this: harvestCooldown <= 0
        return harvestable;
    }
    
    public int getFruitCount() {
        return fruitCount;
    }
}