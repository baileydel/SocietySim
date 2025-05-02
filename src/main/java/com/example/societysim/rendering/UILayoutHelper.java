package com.example.societysim.rendering;

import org.joml.Vector2f;

/**
 * Helper class for UI layout calculations.
 * Supports grid-based positioning, alignment, and responsive layouts.
 */
public class UILayoutHelper {
    // Screen dimensions
    private int screenWidth;
    private int screenHeight;
    
    // Layout constants
    private static final float DEFAULT_PADDING = 10.0f;
    private static final float DEFAULT_MARGIN = 5.0f;
    private static final float DEFAULT_ELEMENT_HEIGHT = 20.0f;
    
    /**
     * Creates a new layout helper with the specified screen dimensions.
     * 
     * @param screenWidth the screen width
     * @param screenHeight the screen height
     */
    public UILayoutHelper(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }
    
    /**
     * Updates the screen dimensions.
     * Call this when the window is resized.
     * 
     * @param width the new screen width
     * @param height the new screen height
     */
    public void setScreenDimensions(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
    }
    
    /**
     * Gets the screen width.
     * 
     * @return the screen width
     */
    public int getScreenWidth() {
        return screenWidth;
    }
    
    /**
     * Gets the screen height.
     * 
     * @return the screen height
     */
    public int getScreenHeight() {
        return screenHeight;
    }
    
    /**
     * Calculates a position relative to the screen edge.
     * 
     * @param horizontal horizontal position (0.0 = left, 1.0 = right)
     * @param vertical vertical position (0.0 = top, 1.0 = bottom)
     * @param width element width
     * @param height element height
     * @param margin margin from screen edge
     * @return position as Vector2f (x, y)
     */
    public Vector2f calculatePosition(float horizontal, float vertical, float width, float height, float margin) {
        float x, y;
        
        // Calculate horizontal position
        if (horizontal <= 0.0f) {
            x = margin; // Left-aligned
        } else if (horizontal >= 1.0f) {
            x = screenWidth - width - margin; // Right-aligned
        } else {
            x = (screenWidth - width) * horizontal; // Proportional
        }
        
        // Calculate vertical position
        if (vertical <= 0.0f) {
            y = margin; // Top-aligned
        } else if (vertical >= 1.0f) {
            y = screenHeight - height - margin; // Bottom-aligned
        } else {
            y = (screenHeight - height) * vertical; // Proportional
        }
        
        return new Vector2f(x, y);
    }
    
    /**
     * Calculates a position relative to the screen edge with default margin.
     * 
     * @param horizontal horizontal position (0.0 = left, 1.0 = right)
     * @param vertical vertical position (0.0 = top, 1.0 = bottom)
     * @param width element width
     * @param height element height
     * @return position as Vector2f (x, y)
     */
    public Vector2f calculatePosition(float horizontal, float vertical, float width, float height) {
        return calculatePosition(horizontal, vertical, width, height, DEFAULT_MARGIN);
    }
    
    /**
     * Creates a grid layout definition.
     * 
     * @param x top-left x coordinate
     * @param y top-left y coordinate
     * @param columns number of columns
     * @param rows number of rows
     * @param cellWidth width of each cell
     * @param cellHeight height of each cell
     * @param padding padding between cells
     * @return a new grid layout
     */
    public GridLayout createGrid(float x, float y, int columns, int rows, float cellWidth, float cellHeight, float padding) {
        return new GridLayout(x, y, columns, rows, cellWidth, cellHeight, padding);
    }
    
    /**
     * Creates a grid layout definition with default padding.
     * 
     * @param x top-left x coordinate
     * @param y top-left y coordinate
     * @param columns number of columns
     * @param rows number of rows
     * @param cellWidth width of each cell
     * @param cellHeight height of each cell
     * @return a new grid layout
     */
    public GridLayout createGrid(float x, float y, int columns, int rows, float cellWidth, float cellHeight) {
        return new GridLayout(x, y, columns, rows, cellWidth, cellHeight, DEFAULT_PADDING);
    }
    
    /**
     * Represents a grid layout for organizing UI elements.
     */
    public class GridLayout {
        private float x, y;
        private int columns, rows;
        private float cellWidth, cellHeight;
        private float padding;
        
        /**
         * Creates a new grid layout.
         * 
         * @param x top-left x coordinate
         * @param y top-left y coordinate
         * @param columns number of columns
         * @param rows number of rows
         * @param cellWidth width of each cell
         * @param cellHeight height of each cell
         * @param padding padding between cells
         */
        public GridLayout(float x, float y, int columns, int rows, float cellWidth, float cellHeight, float padding) {
            this.x = x;
            this.y = y;
            this.columns = columns;
            this.rows = rows;
            this.cellWidth = cellWidth;
            this.cellHeight = cellHeight;
            this.padding = padding;
        }
        
        /**
         * Gets the position of a cell in the grid.
         * 
         * @param column column index (0-based)
         * @param row row index (0-based)
         * @return position as Vector2f (x, y)
         */
        public Vector2f getCellPosition(int column, int row) {
            if (column < 0 || column >= columns || row < 0 || row >= rows) {
                throw new IllegalArgumentException("Cell position out of bounds");
            }
            
            float cellX = x + column * (cellWidth + padding);
            float cellY = y + row * (cellHeight + padding);
            
            return new Vector2f(cellX, cellY);
        }
        
        /**
         * Gets the total width of the grid.
         * 
         * @return the total width
         */
        public float getTotalWidth() {
            return columns * cellWidth + (columns - 1) * padding;
        }
        
        /**
         * Gets the total height of the grid.
         * 
         * @return the total height
         */
        public float getTotalHeight() {
            return rows * cellHeight + (rows - 1) * padding;
        }
        
        /**
         * Gets the width of each cell.
         * 
         * @return the cell width
         */
        public float getCellWidth() {
            return cellWidth;
        }
        
        /**
         * Gets the height of each cell.
         * 
         * @return the cell height
         */
        public float getCellHeight() {
            return cellHeight;
        }
    }
    
    /**
     * Represents a vertical layout for stacking UI elements.
     */
    public class VerticalLayout {
        private float x, y;
        private float width;
        private float elementHeight;
        private float spacing;
        private int currentRow;
        
        /**
         * Creates a new vertical layout.
         * 
         * @param x left x coordinate
         * @param y top y coordinate
         * @param width width of each element
         * @param elementHeight height of each element
         * @param spacing spacing between elements
         */
        public VerticalLayout(float x, float y, float width, float elementHeight, float spacing) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.elementHeight = elementHeight;
            this.spacing = spacing;
            this.currentRow = 0;
        }
        
        /**
         * Gets the position for the next element in the layout.
         * 
         * @return position as Vector2f (x, y)
         */
        public Vector2f nextPosition() {
            float posY = y + currentRow * (elementHeight + spacing);
            currentRow++;
            return new Vector2f(x, posY);
        }
        
        /**
         * Gets the position for the next element with a custom height.
         * 
         * @param height custom element height
         * @return position as Vector2f (x, y)
         */
        public Vector2f nextPosition(float height) {
            float posY = y + currentRow * (elementHeight + spacing);
            currentRow++;
            return new Vector2f(x, posY);
        }
        
        /**
         * Resets the layout to the first element.
         */
        public void reset() {
            currentRow = 0;
        }
        
        /**
         * Gets the total height of the layout based on the current row.
         * 
         * @return the total height
         */
        public float getTotalHeight() {
            return currentRow * (elementHeight + spacing) - spacing;
        }
        
        /**
         * Gets the width of the layout.
         * 
         * @return the layout width
         */
        public float getWidth() {
            return width;
        }
    }
}