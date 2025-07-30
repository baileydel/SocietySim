package com.example.societysim.buildings;

import com.example.societysim.engine.ITickable;
import com.example.societysim.items.IPlantable;
import com.example.societysim.items.ItemStack;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.world.Area;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * A farm containing multiple plots where villagers can plant different crops.
 * Each plot can be individually planted and harvested.
 * Now extends Area to allow containing other buildings.
 */
public class Farm extends Area implements ITickable, IRenderable, Selectable {
    private final IPlantable defaultCropType;
    private final List<FarmPlot> plots = new ArrayList<>();
    
    // Track activity status for visual feedback
    private int lastPlantedAmount = 0;
    private int lastPlantedTick = -100;
    private int lastHarvestAmount = 0;
    private int lastHarvestTick = -100;

    // Colors for farm border and background
    private final Vector4f farmBackgroundColor = new Vector4f(0.4f, 0.3f, 0.2f, 1.0f); // Medium brown
    private final Vector4f farmBorderColor = new Vector4f(0.3f, 0.2f, 0.1f, 1.0f); // Dark brown

    // Progress bar colors
    private final Vector4f progressBarBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f); // Gray
    private final Vector4f progressBarFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f); // Bright green

    /**
     * Creates a new farm with multiple plots.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param defaultCropType the default type of crop for this farm
     */
    public Farm(double x, double y, double width, double height, IPlantable defaultCropType) {
        super("Farm", (float) x, (float) y, (float) width, (float) height);
        this.defaultCropType = defaultCropType;
        
        // Create plots within the farm
        createPlots();
    }
    
    /**
     * Creates individual plots within the farm.
     * Arranges plots in a grid pattern with some spacing.
     */
    private void createPlots() {
        float plotSize = 12.0f; // Size of each plot
        float spacing = 2.0f; // Space between plots
        float margin = 4.0f; // Margin from farm edges
        
        float availableWidth = getWidth() - 2 * margin;
        float availableHeight = getHeight() - 2 * margin;
        
        int plotsPerRow = (int) Math.floor((availableWidth + spacing) / (plotSize + spacing));
        int plotsPerCol = (int) Math.floor((availableHeight + spacing) / (plotSize + spacing));
        
        // Ensure we have at least one plot
        plotsPerRow = Math.max(1, plotsPerRow);
        plotsPerCol = Math.max(1, plotsPerCol);
        
        // Center the grid
        float totalGridWidth = plotsPerRow * plotSize + (plotsPerRow - 1) * spacing;
        float totalGridHeight = plotsPerCol * plotSize + (plotsPerCol - 1) * spacing;
        float startX = getX() + (getWidth() - totalGridWidth) / 2;
        float startY = getY() + (getHeight() - totalGridHeight) / 2;
        
        for (int row = 0; row < plotsPerCol; row++) {
            for (int col = 0; col < plotsPerRow; col++) {
                float plotX = startX + col * (plotSize + spacing);
                float plotY = startY + row * (plotSize + spacing);
                plots.add(new FarmPlot(plotX, plotY, plotSize, plotSize));
            }
        }
    }

    public IPlantable getCropType() {
        return defaultCropType;
    }
    
    /**
     * Gets the default crop type for this farm.
     */
    public IPlantable getDefaultCropType() {
        return defaultCropType;
    }
    
    /**
     * Gets all plots in this farm.
     */
    public List<FarmPlot> getPlots() {
        return new ArrayList<>(plots);
    }
    
    /**
     * Finds a plot at the specified coordinates.
     */
    public FarmPlot findPlotAt(float x, float y) {
        for (FarmPlot plot : plots) {
            if (plot.isInside(x, y)) {
                return plot;
            }
        }
        return null;
    }
    
    /**
     * Gets the first empty plot that can be planted.
     */
    public FarmPlot getFirstEmptyPlot() {
        for (FarmPlot plot : plots) {
            if (plot.canPlant()) {
                return plot;
            }
        }
        return null;
    }
    
    /**
     * Gets the first plot with produce ready to harvest.
     */
    public FarmPlot getFirstHarvestableplot() {
        for (FarmPlot plot : plots) {
            if (plot.hasProduceReady()) {
                return plot;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        // Update all plots
        for (FarmPlot plot : plots) {
            plot.tick();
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
     * Plant seeds in the first available plot.
     * This method maintains compatibility with the original Farm interface.
     *
     * @param batches number of batches to plant
     * @return true if planting succeeded
     */
    public boolean plant(int batches) {
        if (batches <= 0) return false;
        
        FarmPlot emptyPlot = getFirstEmptyPlot();
        if (emptyPlot == null) return false;
        
        boolean success = emptyPlot.plant(defaultCropType, batches);
        if (success) {
            // Track for visual feedback
            lastPlantedAmount = batches;
            lastPlantedTick = 60; // Show indicator for 60 ticks
        }
        
        return success;
    }
    
    /**
     * Plant seeds in a specific plot.
     *
     * @param plot the plot to plant in
     * @param cropType the type of crop to plant
     * @param batches number of batches to plant
     * @return true if planting succeeded
     */
    public boolean plantInPlot(FarmPlot plot, IPlantable cropType, int batches) {
        if (plot == null || !plots.contains(plot)) return false;
        
        boolean success = plot.plant(cropType, batches);
        if (success) {
            // Track for visual feedback
            lastPlantedAmount = batches;
            lastPlantedTick = 60; // Show indicator for 60 ticks
        }
        
        return success;
    }

    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Add the building name
        tooltip.addLine(getName());

        // Add default crop type information
        tooltip.addLine("Default Crop: " + defaultCropType.getProduceItem().getDisplayName());

        // Count plot states
        int emptyPlots = 0;
        int growingPlots = 0;
        int readyPlots = 0;
        
        for (FarmPlot plot : plots) {
            if (plot.hasProduceReady()) {
                readyPlots++;
            } else if (plot.isGrowing()) {
                growingPlots++;
            } else if (plot.isEmpty()) {
                emptyPlots++;
            }
        }
        
        tooltip.addLine("Plots: " + plots.size() + " total");
        tooltip.addLine("  Empty: " + emptyPlots);
        tooltip.addLine("  Growing: " + growingPlots);
        tooltip.addLine("  Ready: " + readyPlots);

        return tooltip;
    }

    /**
     * Check if this farm has any empty plots for planting.
     *
     * @return true if the farm has plantable plots
     */
    public boolean canPlant() {
        return getFirstEmptyPlot() != null;
    }

    /**
     * Check if this farm has any produce ready to harvest.
     *
     * @return true if there is produce to harvest
     */
    public boolean hasProduceReady() {
        return getFirstHarvestableplot() != null;
    }

    /**
     * Check if any crops are still growing.
     *
     * @return true if crops are growing
     */
    public boolean isGrowing() {
        for (FarmPlot plot : plots) {
            if (plot.isGrowing()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the average growth progress as a fraction (0.0 to 1.0).
     *
     * @return average growth progress fraction
     */
    public double getGrowthFraction() {
        int growingPlots = 0;
        double totalProgress = 0.0;
        
        for (FarmPlot plot : plots) {
            if (plot.isGrowing()) {
                growingPlots++;
                totalProgress += plot.getGrowthFraction();
            }
        }
        
        return growingPlots > 0 ? totalProgress / growingPlots : 0.0;
    }

    /**
     * Calculate how many batches can be harvested from current produce stock.
     *
     * @return number of available batches
     */
    public int getAvailableBatches() {
        int totalBatches = 0;
        for (FarmPlot plot : plots) {
            if (plot.hasProduceReady() && plot.getCropType() != null) {
                totalBatches += plot.getProduceStock() / plot.getCropType().getProducePerBatch();
            }
        }
        return totalBatches;
    }

    /**
     * Gets the total number of planted batches across all plots.
     */
    public int getPlantedBatches() {
        int total = 0;
        for (FarmPlot plot : plots) {
            total += plot.getPlantedBatches();
        }
        return total;
    }

    /**
     * Gets the average growth progress across all plots.
     */
    public int getGrowProgress() {
        int growingPlots = 0;
        int totalProgress = 0;
        
        for (FarmPlot plot : plots) {
            if (plot.isGrowing()) {
                growingPlots++;
                totalProgress += plot.getGrowProgress();
            }
        }
        
        return growingPlots > 0 ? totalProgress / growingPlots : 0;
    }

    /**
     * Gets the total produce stock across all plots.
     */
    public int getProduceStock() {
        int total = 0;
        for (FarmPlot plot : plots) {
            total += plot.getProduceStock();
        }
        return total;
    }

    /**
     * Harvest up to `maxBatches` worth of produce from the first ready plot.
     * This method maintains compatibility with the original Farm interface.
     *
     * @param maxBatches maximum number of batches to harvest
     * @return ItemStack of harvested produce, or null if none
     */
    public ItemStack harvestProduce(int maxBatches) {
        FarmPlot readyPlot = getFirstHarvestableplot();
        if (readyPlot == null) return null;
        
        ItemStack result = readyPlot.harvestProduce(maxBatches);
        if (result != null) {
            // Track last harvest for visual feedback
            lastHarvestAmount = result.getCount();
            lastHarvestTick = 60; // Show indicator for 60 ticks
        }
        
        return result;
    }
    
    /**
     * Harvest produce from a specific plot.
     *
     * @param plot the plot to harvest from
     * @param maxBatches maximum number of batches to harvest
     * @return ItemStack of harvested produce, or null if none
     */
    public ItemStack harvestProduceFromPlot(FarmPlot plot, int maxBatches) {
        if (plot == null || !plots.contains(plot)) return null;
        
        ItemStack result = plot.harvestProduce(maxBatches);
        if (result != null) {
            // Track last harvest for visual feedback
            lastHarvestAmount = result.getCount();
            lastHarvestTick = 60; // Show indicator for 60 ticks
        }
        
        return result;
    }

    /**
     * Harvest seeds returned per batch as an ItemStack.
     * Uses the first ready plot for compatibility.
     *
     * @param batches number of batches
     * @return ItemStack of harvested seeds, or null if none
     */
    public ItemStack harvestSeeds(int batches) {
        FarmPlot readyPlot = getFirstHarvestableplot();
        if (readyPlot == null) return null;
        
        return readyPlot.harvestSeeds(batches);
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
        
        return farmBackgroundColor; // Medium brown background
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
        // Render farm border
        Vector4f borderColor = isSelected ? 
            new Vector4f(1.0f, 1.0f, 1.0f, 1.0f) : // White for selected
            farmBorderColor; // Dark brown for normal
        renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), borderColor, 2.0f);
        
        // Render all plots
        for (FarmPlot plot : plots) {
            // Render plot background
            renderer.renderRectangle(plot.getX(), plot.getY(), plot.getWidth(), plot.getHeight(), plot.getColor(false));
            
            // Render plot with custom rendering (borders, progress bars, etc.)
            plot.customRender(renderer, isSelected);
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

    // Selectable implementation

    @Override
    public String getDisplayName() {
        return getName() + " (" + defaultCropType.getProduceItem().getDisplayName() + ")";
    }

    @Override
    public String getSelectionType() {
        return "Farm";
    }

    @Override
    public String getSelectionInfo() {
        int emptyPlots = 0;
        int growingPlots = 0;
        int readyPlots = 0;
        
        for (FarmPlot plot : plots) {
            if (plot.hasProduceReady()) {
                readyPlots++;
            } else if (plot.isGrowing()) {
                growingPlots++;
            } else if (plot.isEmpty()) {
                emptyPlots++;
            }
        }
        
        return String.format("Plots: %d total | Empty: %d | Growing: %d | Ready: %d", 
                           plots.size(), emptyPlots, growingPlots, readyPlots);
    }
}