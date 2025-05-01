package com.example.societysim.buildings;


import com.example.societysim.IPlantable;
import com.example.societysim.ItemStack;
import com.example.societysim.Tickable;
import com.example.societysim.Tooltip;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * A farm where you must plant seeds; seedlings take GROW_DURATION
 * ticks to mature into wheat, which you then harvest.
 */
public class Farm extends Building implements Tickable {
    private final IPlantable cropType;
    private int plantedBatches = 0;
    private int growProgress   = 0;
    private int produceStock   = 0;

    // Track activity status for visual feedback
    private int lastPlantedAmount = 0;
    private int lastPlantedTick = -100;
    private int lastHarvestAmount = 0;
    private int lastHarvestTick = -100;

    public Farm(double x, double y, double width, double height, IPlantable cropType) {
        super("Farm", x, y, width, height);
        this.cropType = cropType;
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

        return true;
    }

     /* ITooltipProvider override:
     * Create a specialized tooltip for farms with crop information.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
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
     * @return true if the farm can be planted
     */
    public boolean canPlant() {
        return plantedBatches == 0 && growProgress == 0 && produceStock == 0;
    }

    /**
     * Check if this farm has produce ready to harvest.
     * @return true if there is produce to harvest
     */
    public boolean hasProduceReady() {
        return produceStock > 0;
    }

    /**
     * Check if crops are still growing.
     * @return true if crops are growing
     */
    public boolean isGrowing() {
        return plantedBatches > 0 && growProgress < cropType.getGrowDuration();
    }

    /**
     * Returns the growth progress as a fraction (0.0 to 1.0).
     * @return growth progress fraction
     */
    public double getGrowthFraction() {
        if (plantedBatches == 0) return 0.0;
        return (double) growProgress / cropType.getGrowDuration();
    }

    /**
     * Calculate how many batches can be harvested from current produce stock.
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

        return new ItemStack(cropType.getProduceItem(), amount);
    }

    /**
     * Harvest seeds returned per batch as an ItemStack.
     * @param batches number of batches
     * @return ItemStack of harvested seeds, or null if none
     */
    public ItemStack harvestSeeds(int batches) {
        if (batches <= 0) return null;
        int amount = batches * cropType.getSeedReturnPerBatch();
        return new ItemStack(cropType.getSeedItem(), amount);
    }

    @Override
    public void render(GraphicsContext gc) {
        super.render(gc);

        // Show current produce stock
        gc.setFill(Color.YELLOW);
        gc.fillText("P:" + produceStock,
                getX() + 5,
                getY() + getHeight() - 5);

        // Show planted batches if any
        if (plantedBatches > 0) {
            gc.setFill(Color.LIGHTGREEN);
            gc.fillText("B:" + plantedBatches,
                    getX() + getWidth() - 25,
                    getY() + getHeight() - 5);
        }

        // Draw growth bar if planted
        if (plantedBatches > 0) {
            double frac = (double) growProgress / cropType.getGrowDuration();
            double barW = getWidth(), barH = 4;
            gc.setFill(Color.GRAY);
            gc.fillRect(getX(), getY() - barH - 2, barW, barH);
            gc.setFill(Color.LIMEGREEN);
            gc.fillRect(getX(), getY() - barH - 2, barW * frac, barH);
        }

        // Show planting indicator
        if (lastPlantedTick > 0) {
            double alpha = lastPlantedTick / 60.0;
            gc.setFill(new Color(0, 0.7, 0, alpha));
            gc.fillText("+" + lastPlantedAmount + " planted",
                    getX() + getWidth() / 2 - 25,
                    getY() - 15);
        }

        // Show harvest indicator
        if (lastHarvestTick > 0) {
            double alpha = lastHarvestTick / 60.0;
            gc.setFill(new Color(1, 0.8, 0, alpha));
            gc.fillText("+" + lastHarvestAmount + " harvested",
                    getX() + getWidth() / 2 - 30,
                    getY() - (lastPlantedTick > 0 ? 30 : 15));
        }
    }
}