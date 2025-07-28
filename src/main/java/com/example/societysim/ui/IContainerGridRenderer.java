package com.example.societysim.ui;

import com.example.societysim.entity.IContainer;
import com.example.societysim.items.ItemStack;
import com.example.societysim.rendering.RenderUtils;
import com.example.societysim.rendering.TextRenderer;
import com.example.societysim.rendering.TextureManager;
import com.example.societysim.rendering.Texture;
import com.example.societysim.rendering.WorldRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

/**
 * Renders IContainer contents in a grid layout.
 * Displays items as rectangles with text labels and counts.
 */
public class IContainerGridRenderer {
    
    // Grid layout settings
    private static final float CELL_SIZE = 40.0f;
    private static final float CELL_PADDING = 2.0f;
    private static final float GRID_PADDING = 10.0f;
    private static final int DEFAULT_COLUMNS = 8;
    
    // Visual styling
    private static final Vector4f GRID_BACKGROUND_COLOR = new Vector4f(0.1f, 0.1f, 0.1f, 0.9f);
    private static final Vector4f CELL_BACKGROUND_COLOR = new Vector4f(0.3f, 0.3f, 0.3f, 0.8f);
    private static final Vector4f CELL_BORDER_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 1.0f);
    private static final Vector4f ITEM_COLOR = new Vector4f(0.8f, 0.6f, 0.2f, 1.0f);
    private static final Vector4f TEXT_COLOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector4f COUNT_TEXT_COLOR = new Vector4f(0.9f, 0.9f, 0.0f, 1.0f);
    
    // Text renderer for labels
    private TextRenderer textRenderer;
    
    // World renderer for textured rendering
    private WorldRenderer worldRenderer;
    
    // Cache for item textures
    private Map<String, Texture> itemTextureCache = new HashMap<>();
    
    // Grid configuration
    private int columns;
    private float cellSize;
    private float cellPadding;
    private float gridPadding;
    
    /**
     * Creates a new container grid renderer.
     *
     * @param textRenderer the text renderer for item labels
     * @param worldRenderer the world renderer for textured rendering
     */
    public IContainerGridRenderer(TextRenderer textRenderer, WorldRenderer worldRenderer) {
        this.textRenderer = textRenderer;
        this.worldRenderer = worldRenderer;
        this.columns = DEFAULT_COLUMNS;
        this.cellSize = CELL_SIZE;
        this.cellPadding = CELL_PADDING;
        this.gridPadding = GRID_PADDING;
    }
    
    /**
     * Creates a new container grid renderer with custom grid settings.
     *
     * @param textRenderer the text renderer for item labels
     * @param worldRenderer the world renderer for textured rendering
     * @param columns the number of columns in the grid
     * @param cellSize the size of each grid cell
     */
    public IContainerGridRenderer(TextRenderer textRenderer, WorldRenderer worldRenderer, int columns, float cellSize) {
        this.textRenderer = textRenderer;
        this.worldRenderer = worldRenderer;
        this.columns = columns;
        this.cellSize = cellSize;
        this.cellPadding = CELL_PADDING;
        this.gridPadding = GRID_PADDING;
    }
    
    /**
     * Renders the container contents as a grid at the specified position.
     *
     * @param container the container to render
     * @param x the x-position of the grid's top-left corner
     * @param y the y-position of the grid's top-left corner
     * @param projectionMatrix the projection matrix for rendering
     */
    public void renderGrid(IContainer container, float x, float y, Matrix4f projectionMatrix) {
        List<ItemStack> stacks = container.getStacks();
        if (stacks.isEmpty()) {
            return; // Nothing to render
        }
        
        // Calculate grid dimensions
        int rows = (int) Math.ceil((double) stacks.size() / columns);
        float totalWidth = columns * cellSize + (columns - 1) * cellPadding + 2 * gridPadding;
        float totalHeight = rows * cellSize + (rows - 1) * cellPadding + 2 * gridPadding;
        
        // Render grid background
        renderGridBackground(x, y, totalWidth, totalHeight);
        
        // Render each item stack in the grid
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            
            // Calculate cell position
            int row = i / columns;
            int col = i % columns;
            
            float cellX = x + gridPadding + col * (cellSize + cellPadding);
            float cellY = y + gridPadding + row * (cellSize + cellPadding);
            
            // Render the item stack cell
            renderItemStackCell(stack, cellX, cellY, projectionMatrix);
        }
    }
    
    /**
     * Renders the container contents as a grid with a title at the specified position.
     *
     * @param container the container to render
     * @param title the title to display above the grid
     * @param x the x-position of the grid's top-left corner
     * @param y the y-position of the grid's top-left corner
     * @param projectionMatrix the projection matrix for rendering
     */
    public void renderGridWithTitle(IContainer container, String title, float x, float y, Matrix4f projectionMatrix) {
        // Render title
        float titleHeight = 20.0f;
        textRenderer.renderText(title, x + gridPadding, y + gridPadding, 1.0f, TEXT_COLOR);
        
        // Render grid below title
        renderGrid(container, x, y + titleHeight + gridPadding, projectionMatrix);
    }
    
    /**
     * Calculates the total size needed to render the container grid.
     *
     * @param container the container to calculate size for
     * @return an array containing [width, height] of the grid
     */
    public float[] calculateGridSize(IContainer container) {
        List<ItemStack> stacks = container.getStacks();
        if (stacks.isEmpty()) {
            return new float[]{0, 0};
        }
        
        int rows = (int) Math.ceil((double) stacks.size() / columns);
        float totalWidth = columns * cellSize + (columns - 1) * cellPadding + 2 * gridPadding;
        float totalHeight = rows * cellSize + (rows - 1) * cellPadding + 2 * gridPadding;
        
        return new float[]{totalWidth, totalHeight};
    }
    
    /**
     * Calculates the total size needed to render the container grid with a title.
     *
     * @param container the container to calculate size for
     * @return an array containing [width, height] of the grid including title
     */
    public float[] calculateGridSizeWithTitle(IContainer container) {
        float[] gridSize = calculateGridSize(container);
        float titleHeight = 20.0f;
        
        return new float[]{gridSize[0], gridSize[1] + titleHeight + gridPadding};
    }
    
    /**
     * Renders the background of the grid.
     *
     * @param x the x-position
     * @param y the y-position
     * @param width the width
     * @param height the height
     */
    private void renderGridBackground(float x, float y, float width, float height) {
        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        
        // Render background rectangle
        RenderUtils.renderRectangle(x, y, width, height, GRID_BACKGROUND_COLOR, new Matrix4f().identity());
        
        // Render border
        RenderUtils.renderOutline(x, y, width, height, CELL_BORDER_COLOR, new Matrix4f().identity(), 1.0f);
        
        glDisable(GL_BLEND);
    }
    
    /**
     * Renders a single item stack cell.
     *
     * @param stack the item stack to render
     * @param x the x-position of the cell
     * @param y the y-position of the cell
     * @param projectionMatrix the projection matrix for text rendering
     */
    private void renderItemStackCell(ItemStack stack, float x, float y, Matrix4f projectionMatrix) {
        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        
        // Render cell background
        RenderUtils.renderRectangle(x, y, cellSize, cellSize, CELL_BACKGROUND_COLOR, new Matrix4f().identity());
        
        // Render cell border
        RenderUtils.renderOutline(x, y, cellSize, cellSize, CELL_BORDER_COLOR, new Matrix4f().identity(), 1.0f);
        
        // Render item texture or fallback to colored rectangle
        float itemMargin = 4.0f;
        float itemSize = cellSize - 2 * itemMargin;
        float itemX = x + itemMargin;
        float itemY = y + itemMargin;
        
        Texture itemTexture = getItemTexture(stack.getItem().getId());
        if (itemTexture != null && itemTexture.isLoaded() && worldRenderer != null) {
            // Render textured item
            worldRenderer.setTexture(itemTexture);
            worldRenderer.renderTexturedRectangle(itemX, itemY, itemSize, itemSize, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            worldRenderer.disableTexture();
        } else {
            // Fallback to colored rectangle
            RenderUtils.renderRectangle(itemX, itemY, itemSize, itemSize, ITEM_COLOR, new Matrix4f().identity());
        }
        
        glDisable(GL_BLEND);
        
        // Render item count if greater than 1
        if (stack.getCount() > 1) {
            String countText = String.valueOf(stack.getCount());
            float countX = x + cellSize - 15.0f;
            float countY = y + 2.0f;
            float textScale = 0.5f;
            
            // Add a small background for count text for better visibility
            float countBgWidth = countText.length() * 6.0f + 4.0f;
            float countBgHeight = 10.0f;
            RenderUtils.renderRectangle(countX - 2.0f, countY - 1.0f, countBgWidth, countBgHeight, 
                                      new Vector4f(0.0f, 0.0f, 0.0f, 0.7f), new Matrix4f().identity());
            
            textRenderer.renderText(countText, countX, countY, textScale, COUNT_TEXT_COLOR);
        }
    }
    
    /**
     * Gets or loads the texture for an item based on its ID.
     * Textures are expected to be in src/main/resources/textures/items/{itemId}.png
     *
     * @param itemId the item ID
     * @return the texture, or null if not found or failed to load
     */
    private Texture getItemTexture(String itemId) {
        // Check cache first
        if (itemTextureCache.containsKey(itemId)) {
            return itemTextureCache.get(itemId);
        }
        
        // Try to load texture
        String texturePath = "src/main/resources/textures/items/" + itemId + ".png";
        Texture texture = TextureManager.getInstance().loadTexture(texturePath);
        
        // Cache the result (even if null, to avoid repeated failed loads)
        itemTextureCache.put(itemId, texture);
        
        if (texture == null) {
            System.out.println("Could not load texture for item: " + itemId + " at path: " + texturePath);
        }
        
        return texture;
    }
    
    /**
     * Checks if a point is within the grid bounds.
     *
     * @param container the container being rendered
     * @param gridX the x-position of the grid
     * @param gridY the y-position of the grid
     * @param pointX the x-coordinate to check
     * @param pointY the y-coordinate to check
     * @return true if the point is within the grid
     */
    public boolean isPointInGrid(IContainer container, float gridX, float gridY, float pointX, float pointY) {
        float[] size = calculateGridSize(container);
        return pointX >= gridX && pointX <= gridX + size[0] &&
               pointY >= gridY && pointY <= gridY + size[1];
    }
    
    /**
     * Gets the item stack at the specified grid coordinates.
     *
     * @param container the container being rendered
     * @param gridX the x-position of the grid
     * @param gridY the y-position of the grid
     * @param pointX the x-coordinate to check
     * @param pointY the y-coordinate to check
     * @return the item stack at the position, or null if none
     */
    public ItemStack getItemStackAtPosition(IContainer container, float gridX, float gridY, float pointX, float pointY) {
        if (!isPointInGrid(container, gridX, gridY, pointX, pointY)) {
            return null;
        }
        
        // Calculate which cell was clicked
        float relativeX = pointX - gridX - gridPadding;
        float relativeY = pointY - gridY - gridPadding;
        
        int col = (int) (relativeX / (cellSize + cellPadding));
        int row = (int) (relativeY / (cellSize + cellPadding));
        
        // Check if click is within cell bounds (not in padding)
        float cellStartX = col * (cellSize + cellPadding);
        float cellStartY = row * (cellSize + cellPadding);
        
        if (relativeX < cellStartX || relativeX > cellStartX + cellSize ||
            relativeY < cellStartY || relativeY > cellStartY + cellSize) {
            return null; // Clicked in padding area
        }
        
        // Calculate index and return item stack
        int index = row * columns + col;
        List<ItemStack> stacks = container.getStacks();
        
        if (index >= 0 && index < stacks.size()) {
            return stacks.get(index);
        }
        
        return null;
    }
    
    // Getters and setters for configuration
    
    public int getColumns() {
        return columns;
    }
    
    public void setColumns(int columns) {
        this.columns = Math.max(1, columns);
    }
    
    public float getCellSize() {
        return cellSize;
    }
    
    public void setCellSize(float cellSize) {
        this.cellSize = Math.max(10.0f, cellSize);
    }
    
    public float getCellPadding() {
        return cellPadding;
    }
    
    public void setCellPadding(float cellPadding) {
        this.cellPadding = Math.max(0.0f, cellPadding);
    }
    
    public float getGridPadding() {
        return gridPadding;
    }
    
    public void setGridPadding(float gridPadding) {
        this.gridPadding = Math.max(0.0f, gridPadding);
    }
}