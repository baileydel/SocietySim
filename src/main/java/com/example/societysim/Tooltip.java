package com.example.societysim;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * A tooltip that can be rendered on the canvas.
 * Contains text lines and styling information.
 */
public class Tooltip {
    private final List<String> lines = new ArrayList<>();
    private double x, y;
    private Color backgroundColor = Color.web("#000000CC"); // Default: semi-transparent black
    private Color textColor = Color.WHITE;
    private double padding = 5;
    private double lineSpacing = 2;

    /**
     * Creates a tooltip at the specified position with initial text.
     * 
     * @param x X position
     * @param y Y position
     * @param text Initial tooltip text (may contain newlines)
     */
    public Tooltip(double x, double y, String text) {
        this.x = x;
        this.y = y;
        
        if (text != null && !text.isEmpty()) {
            for (String line : text.split("\\n")) {
                lines.add(line);
            }
        }
    }

    /**
     * Creates an empty tooltip at the specified position.
     */
    public Tooltip(double x, double y) {
        this(x, y, null);
    }

    /**
     * Adds a single line of text to this tooltip.
     * 
     * @param line Text line to add
     * @return this tooltip for method chaining
     */
    public Tooltip addLine(String line) {
        lines.add(line);
        return this;
    }
    
    /**
     * Sets the tooltip position.
     * 
     * @param x X position
     * @param y Y position
     * @return this tooltip for method chaining
     */
    public Tooltip setPosition(double x, double y) {
        this.x = x;
        this.y = y;
        return this;
    }
    
    /**
     * Sets background and text colors.
     * 
     * @param backgroundColor Background color
     * @param textColor Text color
     * @return this tooltip for method chaining
     */
    public Tooltip setColors(Color backgroundColor, Color textColor) {
        this.backgroundColor = backgroundColor;
        this.textColor = textColor;
        return this;
    }
    
    /**
     * Sets the text color.
     * 
     * @param textColor Text color
     * @return this tooltip for method chaining
     */
    public Tooltip setTextColor(Color textColor) {
        this.textColor = textColor;
        return this;
    }
    
    /**
     * Sets the padding around text.
     * 
     * @param padding Padding in pixels
     * @return this tooltip for method chaining
     */
    public Tooltip setPadding(double padding) {
        this.padding = padding;
        return this;
    }

    /**
     * Sets the line spacing between text lines.
     * 
     * @param lineSpacing Spacing in pixels
     * @return this tooltip for method chaining
     */
    public Tooltip setLineSpacing(double lineSpacing) {
        this.lineSpacing = lineSpacing;
        return this;
    }

    /**
     * Renders this tooltip on the given GraphicsContext.
     * 
     * @param gc GraphicsContext to render on
     */
    public void render(GraphicsContext gc) {
        if (lines.isEmpty()) return;
        
        Font originalFont = gc.getFont();
        
        // Calculate tooltip dimensions
        double width = 0;
        double height = 0;
        double lineHeight = 0;
        
        Text textNode = new Text();
        textNode.setFont(gc.getFont());
        
        for (String line : lines) {
            textNode.setText(line);
            width = Math.max(width, textNode.getLayoutBounds().getWidth());
            lineHeight = textNode.getLayoutBounds().getHeight();
            height += lineHeight + lineSpacing;
        }
        
        // Adjust height for the last line (doesn't need spacing)
        height = Math.max(0, height - lineSpacing) + padding * 2;
        width += padding * 2;
        
        // Draw background
        gc.setFill(backgroundColor);
        gc.fillRect(x, y, width, height);
        
        // Draw text
        gc.setFill(textColor);
        double textY = y + padding + lineHeight;
        
        for (String line : lines) {
            gc.fillText(line, x + padding, textY);
            textY += lineHeight + lineSpacing;
        }
        
        // Restore original font if changed
        gc.setFont(originalFont);
    }
}