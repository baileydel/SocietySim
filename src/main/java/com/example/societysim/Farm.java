package com.example.societysim;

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
    }

    /**
     * Plant `batches` worth of seeds (villager must remove seeds from inventory beforehand).
     */
    public boolean plant(int batches) {
        if (batches <= 0) return false;
        plantedBatches += batches;
        return true;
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
     */
    public ItemStack harvestProduce(int maxBatches) {
        int readyBatches = produceStock / cropType.getProducePerBatch();
        int toHarvest    = Math.min(maxBatches, readyBatches);
        if (toHarvest <= 0) return null;
        int amount = toHarvest * cropType.getProducePerBatch();
        produceStock -= amount;
        return new ItemStack(cropType.getProduceItem(), amount);
    }

    /**
     * Harvest seeds returned per batch as an ItemStack.
     */
    public ItemStack harvestSeeds(int batches) {
        if (batches <= 0) return null;
        int amount = batches * cropType.getSeedReturnPerBatch();
        return new ItemStack(cropType.getSeedItem(), amount);
    }

    @Override
    public void render(GraphicsContext gc) {
        super.render(gc);
        // show current produce stock
        gc.setFill(Color.YELLOW);
        gc.fillText("P:" + produceStock,
                getX() + 5,
                getY() + getHeight() - 5);
        // draw growth bar if planted
        if (plantedBatches > 0) {
            double frac = (double) growProgress / cropType.getGrowDuration();
            double barW = getWidth(), barH = 4;
            gc.setFill(Color.GRAY);
            gc.fillRect(getX(), getY() - barH - 2, barW, barH);
            gc.setFill(Color.LIMEGREEN);
            gc.fillRect(getX(), getY() - barH - 2, barW * frac, barH);
        }
    }
}
