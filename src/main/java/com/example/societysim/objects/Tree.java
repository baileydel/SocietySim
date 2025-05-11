package com.example.societysim.objects;

import com.example.societysim.buildings.Building;
import com.example.societysim.engine.ITickable;
import com.example.societysim.items.Apple;
import com.example.societysim.items.ItemStack;
import com.example.societysim.items.Stick;
import com.example.societysim.items.Wood;
import com.example.societysim.entity.Entity;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a tree in the game world that can be harvested for wood, apples, and sticks.
 * Trees grow over time and can be in different growth stages.
 * Updated to implement IRenderable for unified rendering.
 */
public class Tree extends Building implements ITickable, IRenderable {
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
    private static final Vector4f SELECTED_COLOR = new Vector4f(0.3f, 0.7f, 0.3f, 1.0f); // Highlighted green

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

    // Rest of the existing tree methods...

    // IRenderable implementation overrides

    @Override
    public float[] getVertices() {
        // For trees, we'll use a more complex shape - a trunk and a canopy
        // This is a simplified representation

        float trunkWidth = getWidth() * 0.3f;
        float trunkHeight = getHeight() * 0.4f;
        float canopyWidth = getWidth();
        float canopyHeight = getHeight() * 0.7f;

        // 8 vertices: 4 for trunk, 4 for canopy
        return new float[] {
                // Trunk vertices (relative to origin)
                (getWidth() - trunkWidth) / 2, getHeight() - trunkHeight, 0.0f,   // Top-left
                (getWidth() + trunkWidth) / 2, getHeight() - trunkHeight, 0.0f,   // Top-right
                (getWidth() + trunkWidth) / 2, getHeight(), 0.0f,                 // Bottom-right
                (getWidth() - trunkWidth) / 2, getHeight(), 0.0f,                 // Bottom-left

                // Canopy vertices (relative to origin)
                0.0f, 0.0f, 0.0f,                       // Top-left
                canopyWidth, 0.0f, 0.0f,                // Top-right
                canopyWidth, canopyHeight, 0.0f,        // Bottom-right
                0.0f, canopyHeight, 0.0f                // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // 12 indices: 6 for trunk (2 triangles), 6 for canopy (2 triangles)
        return new int[] {
                // Trunk triangles
                0, 1, 2,
                0, 2, 3,

                // Canopy triangles
                4, 5, 6,
                4, 6, 7
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        // Return appropriate color based on growth stage and selection state
        if (isSelected) {
            return SELECTED_COLOR;
        }

        switch (growthStage) {
            case SAPLING: return SAPLING_COLOR;
            case YOUNG: return YOUNG_COLOR;
            case MATURE: return MATURE_COLOR;
            case OLD: return OLD_COLOR;
            default: return MATURE_COLOR;
        }
    }

    @Override
    public RenderableType getType() {
        return RenderableType.TREE;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add custom rendering for fruits if needed
        if ((growthStage == GrowthStage.MATURE || growthStage == GrowthStage.OLD) && fruitCount > 0) {
            renderFruits(renderer, isSelected);
        }

        // Add selection highlight
        if (isSelected) {
            renderer.renderOutline(getX(), getY(), getWidth(), getHeight(),
                    new Vector4f(1.0f, 1.0f, 0.0f, 1.0f), 2.0f);
        }
    }

    /**
     * Renders fruit indicators on the tree.
     *
     * @param renderer the world renderer
     * @param isSelected whether the tree is selected
     */
    private void renderFruits(WorldRenderer renderer, boolean isSelected) {
        // Make the selected tree's fruits more noticeable
        float fruitSize = isSelected ? 6.0f : 4.0f;
        Vector4f fruitColor = new Vector4f(1.0f, 0.0f, 0.0f, 1.0f); // Red

        // Distribute fruits evenly across the tree canopy
        for (int i = 0; i < fruitCount; i++) {
            float fruitX = getX() + getWidth() * (0.3f + (0.5f * i / Math.max(1, fruitCount - 1)));
            float fruitY = getY() + getHeight() * 0.3f;

            // Render a small red circle for each fruit
            renderer.renderFilledCircle(fruitX, fruitY, fruitSize, 8, fruitColor);
        }
    }

    // Existing methods...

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

    private void advanceToStage(GrowthStage newStage) {
        this.growthStage = newStage;
        initializeForStage();
    }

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
        if (!harvestable) {
            return harvested;
        }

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
        return harvestable;
    }

    public int getFruitCount() {
        return fruitCount;
    }
}