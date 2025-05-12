package com.example.societysim.objects;

import com.example.societysim.buildings.Building;
import com.example.societysim.engine.ITickable;
import com.example.societysim.items.Cobblestone;
import com.example.societysim.items.ItemStack;
import com.example.societysim.entity.Entity;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a stone in the game world that can be mined for cobblestone.
 * Stones have different sizes which affect how much cobblestone they yield.
 * Updated to implement IRenderable for unified rendering.
 */
public class Stone extends Building implements ITickable, IRenderable {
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
        setColor(getStoneColor(false));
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
        // Stone-specific tick logic goes here if needed
    }

    /**
     * Mines the stone, yielding cobblestone based on the stone's size.
     *
     * @param entity the entity mining the stone
     * @return list of item stacks mined
     */
    public List<ItemStack> mine(Entity entity) {
        List<ItemStack> mined = new ArrayList<>();

        // Check if stone is minable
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

    // IRenderable implementation overrides

    @Override
    public float[] getVertices() {
        // For stones, we'll use a simple quad shape but with small randomization
        // to make them look more rock-like

        float width = getWidth();
        float height = getHeight();

        // Add some randomization to vertices to make the stone look more natural
        float jitter = Math.min(width, height) * 0.15f; // 15% jitter

        // Get random offsets based on stone ID to ensure consistent shape
        Random r = new Random((long)(getX() * 10000 + getY()));
        float topLeftX = r.nextFloat() * jitter - jitter/2;
        float topLeftY = r.nextFloat() * jitter - jitter/2;
        float topRightX = r.nextFloat() * jitter - jitter/2;
        float topRightY = r.nextFloat() * jitter - jitter/2;
        float bottomRightX = r.nextFloat() * jitter - jitter/2;
        float bottomRightY = r.nextFloat() * jitter - jitter/2;
        float bottomLeftX = r.nextFloat() * jitter - jitter/2;
        float bottomLeftY = r.nextFloat() * jitter - jitter/2;

        return new float[] {
                topLeftX, topLeftY, 0.0f,                             // Top-left
                width + topRightX, topRightY, 0.0f,                   // Top-right
                width + bottomRightX, height + bottomRightY, 0.0f,    // Bottom-right
                bottomLeftX, height + bottomLeftY, 0.0f               // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Same as building - two triangles forming a quad
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        if (isSelected) {
            return SELECTED_COLOR;
        }

        return getStoneColor(isSelected);
    }


    public Size getSizeEnum() {
        return size;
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

        // If not harvestable (depleted), use a muted color
        if (!harvestable) {
            return new Vector4f(STONE_COLOR).mul(0.7f); // 70% darker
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

    @Override
    public RenderableType getType() {
        return RenderableType.STONE;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add custom rendering for stones

        // If the stone is depleted, add some visual indicator
        if (!harvestable) {
            // Add cracks or other depletion indicators
            Vector4f depleteColor = new Vector4f(0.3f, 0.3f, 0.3f, 0.4f);
            renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), depleteColor, 1.0f);
        }

        // Add selection highlight
        if (isSelected) {
            Vector4f highlightColor = new Vector4f(1.0f, 0.8f, 0.3f, 1.0f); // Gold highlight
            renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), highlightColor, 2.0f);
        }
    }

    // Getters and setters



    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public boolean isHarvestable() {
        return harvestable;
    }
}