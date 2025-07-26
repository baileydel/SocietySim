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
 * Updated to implement IRenderable for unified rendering and to visually reflect mining depletion.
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
    private static final Vector4f DEPLETED_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 0.7f);      // Faded gray

    // Properties
    private Size size;
    private int health;
    private int maxHealth;
    private boolean harvestable = true;

    // Original dimensions for scaling during depletion
    private float originalWidth;
    private float originalHeight;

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
        this.originalWidth = getWidth();
        this.originalHeight = getHeight();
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


    @Override
    public void tick() {
        // Stone-specific tick logic goes here if needed

        // If we want stones to regenerate over time, we could implement that here
    }

    /**
     * Mines the stone, yielding cobblestone based on the stone's size and reducing its size.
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

        // Calculate health before mining
        int previousHealth = health;

        // Reduce health from mining
        health -= 10;

        // Update the stone's size to reflect mining progress
        updateStoneSize();

        // Get cobblestone based on size
        int cobblestoneAmount = getCobblestoneAmount();
        if (cobblestoneAmount > 0) {
            mined.add(new ItemStack(new Cobblestone(), cobblestoneAmount));
        }

        // Check if stone should be depleted (if health <= 0)
        if (health <= 0) {
            harvestable = false;
            // Stone depletion logic would go here
        }

        return mined;
    }

    /**
     * Updates the stone's dimensions based on its health.
     * As health decreases, the stone becomes smaller.
     */
    private void updateStoneSize() {
        if (health <= 0) {
            // When fully depleted, leave a small remnant
            resizeStone(originalWidth * 0.3f, originalHeight * 0.3f);
            return;
        }

        // Calculate scaling factor based on health percentage
        float healthPercentage = (float) health / maxHealth;

        // Scale dimensions but never go below 30% of original size
        float scaleFactor = 0.3f + (healthPercentage * 0.7f);

        // Calculate new dimensions
        float newWidth = originalWidth * scaleFactor;
        float newHeight = originalHeight * scaleFactor;

        // Resize the stone
        resizeStone(newWidth, newHeight);
    }

    /**
     * Resizes the stone to new dimensions while keeping it centered.
     *
     * @param newWidth the new width
     * @param newHeight the new height
     */
    private void resizeStone(float newWidth, float newHeight) {
        // Store original position
        float oldX = getX();
        float oldY = getY();
        float oldWidth = getWidth();
        float oldHeight = getHeight();

        // Calculate how much to adjust position to keep the stone centered
        float xAdjust = (oldWidth - newWidth) / 2;
        float yAdjust = (oldHeight - newHeight) / 2;

        // Update stone dimensions and position
        setWidth(newWidth);
        setHeight(newHeight);
        setPosition(oldX + xAdjust, oldY + yAdjust);
    }

    /**
     * Sets the stone's width.
     *
     * @param width the new width
     */
    public void setWidth(float width) {
        try {
            java.lang.reflect.Field widthField = Building.class.getDeclaredField("width");
            widthField.setAccessible(true);
            widthField.set(this, width);
        } catch (Exception e) {
            System.err.println("Error setting stone width: " + e.getMessage());
        }
    }

    /**
     * Sets the stone's height.
     *
     * @param height the new height
     */
    public void setHeight(float height) {
        try {
            java.lang.reflect.Field heightField = Building.class.getDeclaredField("height");
            heightField.setAccessible(true);
            heightField.set(this, height);
        } catch (Exception e) {
            System.err.println("Error setting stone height: " + e.getMessage());
        }
    }

    /**
     * Sets the stone's position.
     *
     * @param x the new x-coordinate
     * @param y the new y-coordinate
     */
    public void setPosition(float x, float y) {
        try {
            java.lang.reflect.Field xField = Building.class.getDeclaredField("x");
            xField.setAccessible(true);
            xField.set(this, x);

            java.lang.reflect.Field yField = Building.class.getDeclaredField("y");
            yField.setAccessible(true);
            yField.set(this, y);
        } catch (Exception e) {
            System.err.println("Error setting stone position: " + e.getMessage());
        }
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

        // Add depletion percentage
        int depletionPercent = 100 - (health * 100 / maxHealth);
        tooltip.addLine(String.format("Depletion: %d%%", depletionPercent));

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
        // Scale jitter based on stone health - less jitter for heavily depleted stones
        float healthPercentage = (float) health / maxHealth;
        float jitter = Math.min(width, height) * 0.15f * (harvestable ? healthPercentage : 0.3f);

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
     * Gets the color for this stone, which can vary by size and depletion state.
     *
     * @param isSelected whether the stone is selected
     * @return the color as a Vector4f
     */
    public Vector4f getStoneColor(boolean isSelected) {
        if (isSelected) {
            return SELECTED_COLOR;
        }

        // If health is low, gradually blend to depleted color
        if (health < maxHealth * 0.5f) {
            // Calculate blend factor (0-1) where 0 = half health, 1 = no health
            float blendFactor = 1.0f - (health / (maxHealth * 0.5f));

            // Get the base color based on size
            Vector4f baseColor;
            switch (size) {
                case SMALL:
                    baseColor = SMALL_HIGHLIGHT;
                    break;
                case BOULDER:
                    baseColor = LARGE_SHADOW;
                    break;
                default:
                    baseColor = STONE_COLOR;
                    break;
            }

            // Blend between base color and depleted color
            return new Vector4f(
                    baseColor.x * (1 - blendFactor) + DEPLETED_COLOR.x * blendFactor,
                    baseColor.y * (1 - blendFactor) + DEPLETED_COLOR.y * blendFactor,
                    baseColor.z * (1 - blendFactor) + DEPLETED_COLOR.z * blendFactor,
                    baseColor.w * (1 - blendFactor) + DEPLETED_COLOR.w * blendFactor
            );
        }

        // If not harvestable (fully depleted), use depleted color
        if (!harvestable) {
            return DEPLETED_COLOR;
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
        // Calculate health percentage for visual effects
        float healthPercentage = (float) health / maxHealth;

        // If the stone is being depleted, add visual indicators
        if (healthPercentage < 1.0f && harvestable) {
            // Add cracks or depletion indicators that increase as health decreases
            Vector4f crackColor = new Vector4f(0.3f, 0.3f, 0.3f, 0.3f + (1.0f - healthPercentage) * 0.4f);

            // Draw intersecting lines to represent cracks
            // Number of cracks increases as health decreases
            int crackCount = 2 + (int)((1.0f - healthPercentage) * 5);
            Random r = new Random((long)(getX() * 1000 + getY()));

            for (int i = 0; i < crackCount; i++) {
                // Random start and end points for crack lines
                float startX = getX() + r.nextFloat() * getWidth() * 0.3f;
                float startY = getY() + r.nextFloat() * getHeight();
                float endX = getX() + getWidth() - r.nextFloat() * getWidth() * 0.3f;
                float endY = getY() + r.nextFloat() * getHeight();

                // Draw the crack line
                renderer.renderLine(startX, startY, endX, endY, crackColor, 1.0f);
            }
        }

        // If fully depleted, show rubble-like appearance
        if (!harvestable) {
            // Draw depleted appearance - smaller fragments/pieces
            Vector4f rubbleColor = new Vector4f(0.4f, 0.4f, 0.4f, 0.5f);
            Random r = new Random((long)(getX() * 2000 + getY()));

            // Draw several small stone fragments
            for (int i = 0; i < 4; i++) {
                float fragmentSize = 2.0f + r.nextFloat() * 3.0f;
                float fragmentX = getX() + r.nextFloat() * getWidth();
                float fragmentY = getY() + r.nextFloat() * getHeight();

                renderer.renderFilledCircle(fragmentX, fragmentY, fragmentSize, 8, rubbleColor);
            }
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


    /**
     * Gets the appropriate width for each stone size.
     * Made public and static to allow external dimension calculation.
     *
     * @param size the stone size
     * @return the width for the size
     */
    public static float getWidthForSize(Size size) {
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
     * Made public and static to allow external dimension calculation.
     *
     * @param size the stone size
     * @return the height for the size
     */
    public static float getHeightForSize(Size size) {
        switch (size) {
            case SMALL: return 12.0f;
            case MEDIUM: return 20.0f;
            case LARGE: return 32.0f;
            case BOULDER: return 48.0f;
            default: return 12.0f;
        }
    }

    /**
     * Gets the health percentage of this stone.
     *
     * @return the health percentage (0.0-1.0)
     */
    public float getHealthPercentage() {
        return (float) health / maxHealth;
    }
}