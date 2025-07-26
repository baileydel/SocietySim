package com.example.societysim.buildings;

import com.example.societysim.engine.ITickable;
import com.example.societysim.items.IPlantable;
import com.example.societysim.items.ItemStack;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.world.Area;
import org.joml.Vector4f;

/**
 * A farm where you must plant seeds; seedlings take GROW_DURATION
 * ticks to mature into produce, which you then harvest.
 * Now extends Area to allow containing other buildings.
 */
public class Farm extends Area implements ITickable, IRenderable {
    private final IPlantable cropType;
    private int plantedBatches = 0;
    private int growProgress = 0;
    private int produceStock = 0;

    // Track activity status for visual feedback
    private int lastPlantedAmount = 0;
    private int lastPlantedTick = -100;
    private int lastHarvestAmount = 0;
    private int lastHarvestTick = -100;

    // Colors for different farm states
    private final Vector4f readyToPlantColor = new Vector4f(0.5f, 0.35f, 0.05f, 1.0f); // Brown
    private final Vector4f growingColor = new Vector4f(0.0f, 0.5f, 0.0f, 1.0f); // Green
    private final Vector4f readyToHarvestColor = new Vector4f(0.85f, 0.65f, 0.13f, 1.0f); // Gold

    // Progress bar colors
    private final Vector4f progressBarBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f); // Gray
    private final Vector4f progressBarFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f); // Bright green

    /**
     * Creates a new farm.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param cropType the type of crop to grow
     */
    public Farm(double x, double y, double width, double height, IPlantable cropType) {
        super("Farm", (float) x, (float) y, (float) width, (float) height);
        this.cropType = cropType;

        // Set initial color based on farm state
        updateColor();
    }

    /**
     * Updates the farm's color based on its current state.
     * Color is now handled in getColor() method for rendering.
     */
    private void updateColor() {
        // Color is now dynamically determined in getColor() method
        // This method kept for compatibility but no longer needed
    }

    public IPlantable getCropType() {
        return cropType;
    }

    @Override
    public void tick() {
        if (plantedBatches > 0) {
            growProgress++;
            if (growProgress >= cropType.getGrowDuration()) {
                produceStock += plantedBatches * cropType.getProducePerBatch();
                plantedBatches = 0;
                growProgress = 0;

                // Update color when state changes
                updateColor();
            }
        }

        // Fade out indicators
        if (lastPlantedTick > 0) {
            lastPlantedTick--;
        }
        if (lastHarvestTick > 0) {
            lastHarvestTick--;
        }
    }

    /**
     * Plant `batches` worth of seeds (villager must remove seeds from inventory beforehand).
     *
     * @param batches number of batches to plant
     * @return true if planting succeeded
     */
    public boolean plant(int batches) {
        if (batches <= 0) return false;
        if (plantedBatches > 0) return false; // Already planted

        plantedBatches += batches;

        // Track for visual feedback
        lastPlantedAmount = batches;
        lastPlantedTick = 60; // Show indicator for 60 ticks

        // Update color when state changes
        updateColor();

        return true;
    }

    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Add the building name
        tooltip.addLine(getName());

        // Add crop type information
        tooltip.addLine("Crop: " + cropType.getProduceItem().getDisplayName());

        // Add status information with appropriate coloring
        if (hasProduceReady()) {
            tooltip.addLine("Status: Ready to harvest");
            tooltip.addLine("Produce: " + produceStock);
        } else if (isGrowing()) {
            tooltip.addLine("Status: Growing");
            tooltip.addLine(String.format("Progress: %.1f%%", getGrowthFraction() * 100));
        } else {
            tooltip.addLine("Status: Ready for planting");
        }

        // Yield information
        tooltip.addLine("Yield: " + cropType.getProducePerBatch() + " produce + " +
                cropType.getSeedReturnPerBatch() + " seeds");

        return tooltip;
    }

    /**
     * Check if this farm is ready for planting (no crops growing).
     *
     * @return true if the farm can be planted
     */
    public boolean canPlant() {
        return plantedBatches == 0 && growProgress == 0 && produceStock == 0;
    }

    /**
     * Check if this farm has produce ready to harvest.
     *
     * @return true if there is produce to harvest
     */
    public boolean hasProduceReady() {
        return produceStock > 0;
    }

    /**
     * Check if crops are still growing.
     *
     * @return true if crops are growing
     */
    public boolean isGrowing() {
        return plantedBatches > 0 && growProgress < cropType.getGrowDuration();
    }

    /**
     * Returns the growth progress as a fraction (0.0 to 1.0).
     *
     * @return growth progress fraction
     */
    public double getGrowthFraction() {
        if (plantedBatches == 0) return 0.0;
        return (double) growProgress / cropType.getGrowDuration();
    }

    /**
     * Calculate how many batches can be harvested from current produce stock.
     *
     * @return number of available batches
     */
    public int getAvailableBatches() {
        return produceStock / cropType.getProducePerBatch();
    }

    public int getPlantedBatches() {
        return plantedBatches;
    }

    /** How many ticks of growth have elapsed on the current crop. */
    public int getGrowProgress() {
        return growProgress;
    }

    /** How many units of produce are sitting in stock. */
    public int getProduceStock() {
        return produceStock;
    }

    /**
     * Harvest up to `maxBatches` worth of produce as an ItemStack.
     *
     * @param maxBatches maximum number of batches to harvest
     * @return ItemStack of harvested produce, or null if none
     */
    public ItemStack harvestProduce(int maxBatches) {
        int readyBatches = produceStock / cropType.getProducePerBatch();
        int toHarvest = Math.min(maxBatches, readyBatches);
        if (toHarvest <= 0) return null;

        int amount = toHarvest * cropType.getProducePerBatch();
        produceStock -= amount;

        // Track last harvest for visual feedback
        lastHarvestAmount = amount;
        lastHarvestTick = 60; // Show indicator for 60 ticks

        // Update color when state changes
        if (produceStock == 0) {
            updateColor();
        }

        return new ItemStack(cropType.getProduceItem(), amount);
    }

    /**
     * Harvest seeds returned per batch as an ItemStack.
     *
     * @param batches number of batches
     * @return ItemStack of harvested seeds, or null if none
     */
    public ItemStack harvestSeeds(int batches) {
        if (batches <= 0) return null;
        int amount = batches * cropType.getSeedReturnPerBatch();
        return new ItemStack(cropType.getSeedItem(), amount);
    }

    /**
     * Gets the progress bar background color.
     *
     * @return the progress bar background color
     */
    public Vector4f getProgressBarBgColor() {
        return progressBarBgColor;
    }

    /**
     * Gets the progress bar fill color.
     *
     * @return the progress bar fill color
     */
    public Vector4f getProgressBarFillColor() {
        return progressBarFillColor;
    }

    /**
     * Gets information about the last planting activity.
     *
     * @return an array with [amount, tick count remaining]
     */
    public int[] getLastPlantedInfo() {
        return new int[] { lastPlantedAmount, lastPlantedTick };
    }

    /**
     * Gets information about the last harvesting activity.
     *
     * @return an array with [amount, tick count remaining]
     */
    public int[] getLastHarvestInfo() {
        return new int[] { lastHarvestAmount, lastHarvestTick };
    }

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Simple quad vertices (relative to origin)
        return new float[] {
                0, 0, 0,                    // Top-left
                getWidth(), 0, 0,           // Top-right
                getWidth(), getHeight(), 0, // Bottom-right
                0, getHeight(), 0           // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Two triangles forming a quad
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        if (isSelected) {
            return new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // Cyan for selected
        }
        
        // Return current state color
        if (hasProduceReady()) {
            return readyToHarvestColor;
        } else if (isGrowing()) {
            return growingColor;
        } else {
            return readyToPlantColor;
        }
    }

    @Override
    public float[] getPosition() {
        return new float[] {getX(), getY(), 0.0f};
    }

    @Override
    public float[] getSize() {
        return new float[] {getWidth(), getHeight(), 0.0f};
    }

    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING;
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add a border for selected farms
        if (isSelected) {
            Vector4f borderColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // White
            renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), borderColor, 2.0f);
        }
    }

    /**
     * Checks if a point is inside this farm (for compatibility).
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the farm
     */
    public boolean isInside(float worldX, float worldY) {
        return contains(worldX, worldY);
    }
}