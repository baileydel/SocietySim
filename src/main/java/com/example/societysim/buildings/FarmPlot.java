package com.example.societysim.buildings;

import com.example.societysim.items.IPlantable;
import com.example.societysim.items.ItemStack;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import org.joml.Vector4f;

/**
 * Represents an individual plot of land within a farm where crops can be planted.
 * Each plot can hold one type of crop and has its own growth progress.
 */
public class FarmPlot implements IRenderable, Selectable {
    // Plot dimensions
    private final float x, y, width, height;
    
    // Plot state
    private IPlantable cropType;
    private int plantedBatches = 0;
    private int growProgress = 0;
    private int produceStock = 0;
    
    // Visual colors
    private static final Vector4f EMPTY_PLOT_COLOR = new Vector4f(0.35f, 0.25f, 0.15f, 1.0f); // Dark brown
    private static final Vector4f PLANTED_COLOR = new Vector4f(0.2f, 0.4f, 0.1f, 1.0f); // Dark green
    private static final Vector4f GROWING_COLOR = new Vector4f(0.3f, 0.6f, 0.2f, 1.0f); // Medium green
    private static final Vector4f READY_COLOR = new Vector4f(0.8f, 0.6f, 0.2f, 1.0f); // Golden
    private static final Vector4f SELECTED_COLOR = new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // Cyan
    
    /**
     * Creates a new farm plot.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width of the plot
     * @param height the height of the plot
     */
    public FarmPlot(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }
    
    /**
     * Updates the plot's growth progress.
     */
    public void tick() {
        if (plantedBatches > 0 && cropType != null) {
            growProgress++;
            if (growProgress >= cropType.getGrowDuration()) {
                // Crops are ready to harvest
                produceStock += plantedBatches * cropType.getProducePerBatch();
                plantedBatches = 0;
                growProgress = 0;
            }
        }
    }
    
    /**
     * Plant seeds in this plot.
     *
     * @param cropType the type of crop to plant
     * @param batches number of batches to plant
     * @return true if planting succeeded
     */
    public boolean plant(IPlantable cropType, int batches) {
        if (batches <= 0) return false;
        if (plantedBatches > 0) return false; // Already planted
        if (produceStock > 0) return false; // Has unharvested produce
        
        this.cropType = cropType;
        this.plantedBatches = batches;
        this.growProgress = 0;
        
        return true;
    }
    
    /**
     * Harvest produce from this plot.
     *
     * @param maxBatches maximum number of batches to harvest
     * @return ItemStack of harvested produce, or null if none
     */
    public ItemStack harvestProduce(int maxBatches) {
        if (cropType == null || produceStock <= 0) return null;
        
        int readyBatches = produceStock / cropType.getProducePerBatch();
        int toHarvest = Math.min(maxBatches, readyBatches);
        if (toHarvest <= 0) return null;
        
        int amount = toHarvest * cropType.getProducePerBatch();
        produceStock -= amount;
        
        // Save the cropType before potentially nullifying it
        IPlantable harvestedCropType = cropType;
        
        // Reset plot if all produce is harvested
        if (produceStock <= 0) {
            cropType = null;
        }
        
        return new ItemStack(harvestedCropType.getProduceItem(), amount);
    }
    
    /**
     * Harvest seeds from this plot.
     *
     * @param batches number of batches
     * @return ItemStack of harvested seeds, or null if none
     */
    public ItemStack harvestSeeds(int batches) {
        if (cropType == null || batches <= 0) return null;
        int amount = batches * cropType.getSeedReturnPerBatch();
        return new ItemStack(cropType.getSeedItem(), amount);
    }
    
    /**
     * Check if this plot is empty and ready for planting.
     */
    public boolean isEmpty() {
        return cropType == null && plantedBatches == 0 && produceStock == 0;
    }
    
    /**
     * Check if this plot can be planted.
     */
    public boolean canPlant() {
        return isEmpty();
    }
    
    /**
     * Check if this plot has produce ready to harvest.
     */
    public boolean hasProduceReady() {
        return produceStock > 0;
    }
    
    /**
     * Check if crops are currently growing.
     */
    public boolean isGrowing() {
        return plantedBatches > 0 && cropType != null && growProgress < cropType.getGrowDuration();
    }
    
    /**
     * Get the growth progress as a fraction (0.0 to 1.0).
     */
    public double getGrowthFraction() {
        if (plantedBatches == 0 || cropType == null) return 0.0;
        return (double) growProgress / cropType.getGrowDuration();
    }
    
    /**
     * Check if a point is inside this plot.
     */
    public boolean isInside(float worldX, float worldY) {
        return worldX >= x && worldX <= x + width && worldY >= y && worldY <= y + height;
    }
    
    // Getters
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public IPlantable getCropType() { return cropType; }
    public int getPlantedBatches() { return plantedBatches; }
    public int getGrowProgress() { return growProgress; }
    public int getProduceStock() { return produceStock; }
    
    // IRenderable implementation
    
    @Override
    public float[] getVertices() {
        return new float[] {
            0, 0, 0,                // Top-left
            width, 0, 0,            // Top-right
            width, height, 0,       // Bottom-right
            0, height, 0            // Bottom-left
        };
    }
    
    @Override
    public int[] getIndices() {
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
        
        if (hasProduceReady()) {
            return READY_COLOR;
        } else if (isGrowing()) {
            // Interpolate between planted and growing color based on progress
            float progress = (float) getGrowthFraction();
            return new Vector4f(
                PLANTED_COLOR.x + (GROWING_COLOR.x - PLANTED_COLOR.x) * progress,
                PLANTED_COLOR.y + (GROWING_COLOR.y - PLANTED_COLOR.y) * progress,
                PLANTED_COLOR.z + (GROWING_COLOR.z - PLANTED_COLOR.z) * progress,
                1.0f
            );
        } else if (plantedBatches > 0) {
            return PLANTED_COLOR;
        } else {
            return EMPTY_PLOT_COLOR; // Dark brown for empty plots
        }
    }
    
    @Override
    public float[] getPosition() {
        return new float[] {x, y, 0.0f};
    }
    
    @Override
    public float[] getSize() {
        return new float[] {width, height, 0.0f};
    }
    
    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING;
    }
    
    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Add a border for the plot
        Vector4f borderColor = isSelected ? 
            new Vector4f(1.0f, 1.0f, 1.0f, 1.0f) : // White for selected
            new Vector4f(0.2f, 0.15f, 0.1f, 1.0f);  // Darker brown for normal
        renderer.renderOutline(x, y, width, height, borderColor, 1.0f);
        
        // Show growth progress if growing
        if (isGrowing()) {
            float progress = (float) getGrowthFraction();
            float progressBarWidth = width * 0.8f;
            float progressBarHeight = 2.0f;
            float progressBarX = x + (width - progressBarWidth) / 2;
            float progressBarY = y + height - progressBarHeight - 2.0f;
            
            // Background
            Vector4f bgColor = new Vector4f(0.3f, 0.3f, 0.3f, 0.8f);
            renderer.renderRectangle(progressBarX, progressBarY, progressBarWidth, progressBarHeight, bgColor);
            
            // Progress fill
            Vector4f fillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
            renderer.renderRectangle(progressBarX, progressBarY, progressBarWidth * progress, progressBarHeight, fillColor);
        }
    }
    
    /**
     * Creates a tooltip for this farm plot.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return a tooltip with plot information
     */
    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);
        
        // Add plot title
        tooltip.addLine("Farm Plot");
        
        // Add plot status
        if (isEmpty()) {
            tooltip.addLine("Status: Empty");
            tooltip.addLine("Ready for planting");
        } else if (hasProduceReady() && cropType != null) {
            tooltip.addLine("Status: Ready to harvest");
            tooltip.addLine("Crop: " + cropType.getProduceItem().getDisplayName());
            tooltip.addLine("Produce: " + produceStock);
        } else if (isGrowing() && cropType != null) {
            tooltip.addLine("Status: Growing");
            tooltip.addLine("Crop: " + cropType.getProduceItem().getDisplayName());
            tooltip.addLine("Progress: " + Math.round(getGrowthFraction() * 100) + "%");
        } else {
            // Fallback for any unexpected state
            tooltip.addLine("Status: Unknown");
            tooltip.addLine("Plot may need attention");
        }
        
        // Add position info
        tooltip.addLine("Position: " + Math.round(x) + ", " + Math.round(y));
        
        return tooltip;
    }

    // Selectable implementation

    @Override
    public String getDisplayName() {
        if (isEmpty()) {
            return "Farm Plot (empty)";
        } else if (hasProduceReady() && cropType != null) {
            return "Farm Plot (" + cropType.getProduceItem().getDisplayName() + " ready)";
        } else if (isGrowing() && cropType != null) {
            return "Farm Plot (" + cropType.getProduceItem().getDisplayName() + " growing)";
        } else {
            return "Farm Plot";
        }
    }

    @Override
    public String getSelectionType() {
        return "Farm Plot";
    }

    @Override
    public String getSelectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("Position: (").append(Math.round(x)).append(", ").append(Math.round(y)).append(")");
        
        if (isEmpty()) {
            info.append(" | Status: Empty - Ready for planting");
        } else if (hasProduceReady() && cropType != null) {
            info.append(" | Status: Ready to harvest");
            info.append(" | Crop: ").append(cropType.getProduceItem().getDisplayName());
            info.append(" | Produce: ").append(produceStock);
        } else if (isGrowing() && cropType != null) {
            info.append(" | Status: Growing");
            info.append(" | Crop: ").append(cropType.getProduceItem().getDisplayName());
            info.append(" | Progress: ").append(Math.round(getGrowthFraction() * 100)).append("%");
        }
        
        return info.toString();
    }
}