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
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a tree in the game world that can be harvested for wood, apples, and sticks.
 * Trees grow over time and can be in different growth stages.
 * Updated to implement IRenderable for unified rendering and to visually reflect growth stages.
 * MODIFIED: Added fruitBearing flag to make fruit trees rare.
 */
public class Tree extends Building implements ITickable, IRenderable, Selectable {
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

    // MODIFIED: Added color for fruit-bearing trees to make them visually distinct
    private static final Vector4f FRUIT_TREE_COLOR = new Vector4f(0.2f, 0.5f, 0.1f, 1.0f); // Slightly different shade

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

    // MODIFIED: Add a flag to determine if this tree can bear fruit
    // Only a small percentage of trees will be able to bear fruit
    private boolean fruitBearing = false;

    // MODIFIED: Reduced max fruits per tree
    private static final int MAX_FRUITS = 3; // Reduced from 5

    // MODIFIED: Increased time to grow fruit
    private static final int FRUIT_GROWTH_TIME = 2400; // Doubled from 1200 ticks to grow a fruit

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

        // MODIFIED: Determine if this tree can bear fruit (only 15% chance)
        this.fruitBearing = random.nextFloat() < 0.15f;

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
     * MODIFIED: Creates a new tree with specified fruit-bearing capability.
     * This allows for explicit control over which trees can bear fruit.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param stage the growth stage
     * @param canBearFruit whether this tree can bear fruit
     */
    public Tree(double x, double y, GrowthStage stage, boolean canBearFruit) {
        super("Tree", x, y, getWidthForStage(stage), getHeightForStage(stage));
        this.growthStage = stage;
        this.fruitBearing = canBearFruit;
        initializeForStage();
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

                // MODIFIED: Use a different color for fruit-bearing trees when mature
                if (fruitBearing) {
                    setColor(FRUIT_TREE_COLOR);
                } else {
                    setColor(MATURE_COLOR);
                }
                break;
            case OLD:
                maxHealth = 80;
                harvestable = true;

                // MODIFIED: Use a different color for fruit-bearing trees when old
                if (fruitBearing) {
                    setColor(FRUIT_TREE_COLOR);
                } else {
                    setColor(OLD_COLOR);
                }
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
    public static float getWidthForStage(GrowthStage stage) {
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
    public static float getHeightForStage(GrowthStage stage) {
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

        // Grow fruits, but only for fruit-bearing trees that are mature or old
        if (fruitBearing && (growthStage == GrowthStage.MATURE || growthStage == GrowthStage.OLD)) {
            growFruits();
        }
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
     * Advances the tree to a new growth stage, updating size and appearance.
     *
     * @param newStage the new growth stage
     */
    private void advanceToStage(GrowthStage newStage) {
        // Store original position
        float oldX = getX();
        float oldY = getY();
        float oldWidth = getWidth();
        float oldHeight = getHeight();

        // Calculate how much to adjust position to keep the tree centered
        float newWidth = getWidthForStage(newStage);
        float newHeight = getHeightForStage(newStage);
        float xAdjust = (oldWidth - newWidth) / 2;
        float yAdjust = (oldHeight - newHeight) / 2;

        // Update growth stage
        this.growthStage = newStage;

        // Update tree properties for new stage
        initializeForStage();

        // Update tree dimensions while maintaining its center position
        setWidth(newWidth);
        setHeight(newHeight);
        setPosition(oldX + xAdjust, oldY + yAdjust);

        // Log growth
        System.out.println("Tree advanced to " + newStage + " stage at position: " + getX() + ", " + getY());
    }

    /**
     * Sets the tree's width.
     *
     * @param width the new width
     */
    public void setWidth(float width) {
        // Since Building doesn't have setWidth, we need to implement this method
        // using reflection or create a new Building with the updated dimensions
        try {
            java.lang.reflect.Field widthField = Building.class.getDeclaredField("width");
            widthField.setAccessible(true);
            widthField.set(this, width);
        } catch (Exception e) {
            System.err.println("Error setting tree width: " + e.getMessage());
        }
    }

    /**
     * Sets the tree's height.
     *
     * @param height the new height
     */
    public void setHeight(float height) {
        // Since Building doesn't have setHeight, we need to implement this method
        // using reflection or create a new Building with the updated dimensions
        try {
            java.lang.reflect.Field heightField = Building.class.getDeclaredField("height");
            heightField.setAccessible(true);
            heightField.set(this, height);
        } catch (Exception e) {
            System.err.println("Error setting tree height: " + e.getMessage());
        }
    }

    /**
     * Sets the tree's position.
     *
     * @param x the new x-coordinate
     * @param y the new y-coordinate
     */
    public void setPosition(float x, float y) {
        // Since Building doesn't have setX/setY, we need to implement this method
        // using reflection or create a new Building with the updated position
        try {
            java.lang.reflect.Field xField = Building.class.getDeclaredField("x");
            xField.setAccessible(true);
            xField.set(this, x);

            java.lang.reflect.Field yField = Building.class.getDeclaredField("y");
            yField.setAccessible(true);
            yField.set(this, y);
        } catch (Exception e) {
            System.err.println("Error setting tree position: " + e.getMessage());
        }
    }

    /**
     * Grows fruits on the tree.
     * MODIFIED: Only grows fruits for fruit-bearing trees and at a slower rate.
     */
    private void growFruits() {
        // Only fruit-bearing trees can grow fruits
        if (!fruitBearing) return;

        // Only mature and old trees can grow fruits
        if (growthStage == GrowthStage.MATURE || growthStage == GrowthStage.OLD) {
            if (fruitCount < MAX_FRUITS) {
                fruitGrowthProgress++;

                // MODIFIED: Added a random check to make fruit growth even less predictable
                // Only 75% chance to progress fruit growth each tick
                if (random.nextFloat() < 0.75f) {
                    fruitGrowthProgress++;
                }

                if (fruitGrowthProgress >= FRUIT_GROWTH_TIME) {
                    fruitCount++;
                    fruitGrowthProgress = 0;

                    // Log when a fruit grows
                    System.out.println("A fruit has grown on a tree at " + getX() + ", " + getY() +
                            " (Fruit count: " + fruitCount + ")");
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

        // Get apples based on fruit count, but only from fruit-bearing trees
        if (fruitBearing && fruitCount > 0) {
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

        // MODIFIED: Include fruit-bearing information in tooltip
        String treeType = fruitBearing ? "Fruit Tree" : "Tree";
        tooltip.addLine(treeType + " (" + growthStage.toString() + ")");

        tooltip.addLine(String.format("Health: %d/%d", health, maxHealth));

        // Show fruit count only for fruit-bearing trees
        if (fruitBearing && fruitCount > 0) {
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

        // MODIFIED: Add special note for fruit-bearing trees
        if (fruitBearing) {
            tooltip.addLine("This tree can bear fruit!");
        }

        return tooltip;
    }

    // IRenderable implementation overrides

    @Override
    public float[] getVertices() {
        // For trees, we'll use a more complex shape - a trunk and a canopy
        // Different shapes based on growth stage
        float vertices[];

        switch (growthStage) {
            case SAPLING:
                // Saplings use a simple small triangle with no trunk
                vertices = new float[] {
                        // Single triangle for sapling
                        getWidth()/2, 0, 0,          // Top point
                        0, getHeight(), 0,           // Bottom left
                        getWidth(), getHeight(), 0   // Bottom right
                };
                break;

            case YOUNG:
                // Young trees have a small trunk and simple canopy
                float trunkWidth = getWidth() * 0.2f;
                float trunkHeight = getHeight() * 0.3f;
                float canopyWidth = getWidth();
                float canopyHeight = getHeight() * 0.7f;

                vertices = new float[] {
                        // Trunk vertices (relative to origin)
                        (getWidth() - trunkWidth) / 2, getHeight() - trunkHeight, 0.0f,   // Top-left
                        (getWidth() + trunkWidth) / 2, getHeight() - trunkHeight, 0.0f,   // Top-right
                        (getWidth() + trunkWidth) / 2, getHeight(), 0.0f,                 // Bottom-right
                        (getWidth() - trunkWidth) / 2, getHeight(), 0.0f,                 // Bottom-left

                        // Canopy vertices (relative to origin) - triangular
                        getWidth()/2, 0, 0,                                // Top point
                        0, canopyHeight, 0,                                // Bottom left
                        canopyWidth, canopyHeight, 0                       // Bottom right
                };
                break;

            case MATURE:
            case OLD:
                // Mature and old trees have a proper trunk and fuller canopy
                float matureTrunkWidth = getWidth() * 0.2f;
                float matureTrunkHeight = getHeight() * 0.4f;
                float matureCanopyWidth = getWidth();
                float matureCanopyHeight = getHeight() * 0.7f;

                // Old trees have a slightly wider trunk
                if (growthStage == GrowthStage.OLD) {
                    matureTrunkWidth = getWidth() * 0.25f;
                }

                vertices = new float[] {
                        // Trunk vertices (relative to origin)
                        (getWidth() - matureTrunkWidth) / 2, getHeight() - matureTrunkHeight, 0.0f,   // Top-left
                        (getWidth() + matureTrunkWidth) / 2, getHeight() - matureTrunkHeight, 0.0f,   // Top-right
                        (getWidth() + matureTrunkWidth) / 2, getHeight(), 0.0f,                       // Bottom-right
                        (getWidth() - matureTrunkWidth) / 2, getHeight(), 0.0f,                       // Bottom-left

                        // Canopy vertices (relative to origin) - rounded shape
                        0.0f, matureCanopyHeight * 0.5f, 0.0f,                       // Left middle
                        matureCanopyWidth * 0.5f, 0.0f, 0.0f,                        // Top middle
                        matureCanopyWidth, matureCanopyHeight * 0.5f, 0.0f,          // Right middle
                        matureCanopyWidth * 0.5f, matureCanopyHeight, 0.0f           // Bottom middle
                };
                break;

            default:
                // Fallback to default quad
                vertices = new float[] {
                        0.0f, 0.0f, 0.0f,                       // Top-left
                        getWidth(), 0.0f, 0.0f,                 // Top-right
                        getWidth(), getHeight(), 0.0f,          // Bottom-right
                        0.0f, getHeight(), 0.0f                 // Bottom-left
                };
        }

        return vertices;
    }

    @Override
    public int[] getIndices() {
        // Different indices based on growth stage to match vertex arrangement
        int[] indices;

        switch (growthStage) {
            case SAPLING:
                // Single triangle for sapling
                indices = new int[] {
                        0, 1, 2
                };
                break;

            case YOUNG:
                // Trunk quad (2 triangles) + canopy triangle (1 triangle)
                indices = new int[] {
                        // Trunk triangles
                        0, 1, 2,
                        0, 2, 3,

                        // Canopy triangle
                        4, 5, 6
                };
                break;

            case MATURE:
            case OLD:
                // Trunk quad (2 triangles) + canopy quad (2 triangles)
                indices = new int[] {
                        // Trunk triangles
                        0, 1, 2,
                        0, 2, 3,

                        // Canopy triangles - connecting middle to the corners
                        4, 5, 7,  // Left, top, bottom
                        5, 6, 7   // Top, right, bottom
                };
                break;

            default:
                // Fallback
                indices = new int[] {
                        0, 1, 2,
                        0, 2, 3
                };
        }

        return indices;
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        // Return appropriate color based on growth stage and selection state
        if (isSelected) {
            return SELECTED_COLOR;
        }

        // MODIFIED: Use slightly different colors for fruit-bearing trees
        if (fruitBearing) {
            switch (growthStage) {
                case SAPLING: return SAPLING_COLOR; // Saplings look the same
                case YOUNG: return new Vector4f(0.25f, 0.65f, 0.15f, 1.0f); // Slightly different
                case MATURE:
                case OLD: return FRUIT_TREE_COLOR;
                default: return FRUIT_TREE_COLOR;
            }
        } else {
            switch (growthStage) {
                case SAPLING: return SAPLING_COLOR;
                case YOUNG: return YOUNG_COLOR;
                case MATURE: return MATURE_COLOR;
                case OLD: return OLD_COLOR;
                default: return MATURE_COLOR;
            }
        }
    }

    @Override
    public RenderableType getType() {
        return RenderableType.TREE;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Render trunk in brown for all except saplings
        if (growthStage != GrowthStage.SAPLING) {
            float trunkWidth = getWidth() * (growthStage == GrowthStage.OLD ? 0.25f : 0.2f);
            float trunkHeight = getHeight() * (growthStage == GrowthStage.YOUNG ? 0.3f : 0.4f);
            float trunkX = getX() + (getWidth() - trunkWidth) / 2;
            float trunkY = getY() + getHeight() - trunkHeight;

            // Render trunk as brown rectangle
            renderer.renderRectangle(
                    trunkX, trunkY,
                    trunkWidth, trunkHeight,
                    TRUNK_COLOR
            );
        }

        // Add custom rendering for fruits if needed
        if (fruitBearing && (growthStage == GrowthStage.MATURE || growthStage == GrowthStage.OLD) && fruitCount > 0) {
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

        // Distribute fruits evenly across the tree canopy based on growth stage
        float canopyHeight = (growthStage == GrowthStage.YOUNG) ?
                getHeight() * 0.7f : getHeight() * 0.6f;

        // Determine fruit placement scale based on tree size
        float horizontalSpread = getWidth() * 0.8f;
        float verticalPosition = getY() + canopyHeight * 0.3f;
        float horizontalOffset = getX() + getWidth() * 0.1f;

        for (int i = 0; i < fruitCount; i++) {
            // Get a deterministic but varied position for each fruit
            float xOffset = (float) i / Math.max(1, fruitCount - 1);
            float yOffset = (float) Math.sin(xOffset * Math.PI) * 0.2f; // Slight arc pattern

            float fruitX = horizontalOffset + horizontalSpread * xOffset;
            float fruitY = verticalPosition + canopyHeight * yOffset;

            // Render a small red circle for each fruit
            renderer.renderFilledCircle(fruitX, fruitY, fruitSize, 8, fruitColor);
        }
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

    /**
     * MODIFIED: Check if this tree can bear fruit.
     *
     * @return true if this tree can bear fruit
     */
    public boolean isFruitBearing() {
        return fruitBearing;
    }

    // Selectable interface implementation
    @Override
    public String getDisplayName() {
        String type = fruitBearing ? "Fruit Tree" : "Tree";
        return type + " (" + growthStage.name().toLowerCase() + ")";
    }

    @Override
    public String getSelectionType() {
        return "Tree";
    }

    @Override
    public String getSelectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("Stage: ").append(growthStage.name().toLowerCase());
        info.append(" | Health: ").append(String.format("%.1f/%.1f", health, maxHealth));
        if (fruitBearing) {
            info.append(" | Fruit: ").append(fruitCount);
        }
        return info.toString();
    }
}