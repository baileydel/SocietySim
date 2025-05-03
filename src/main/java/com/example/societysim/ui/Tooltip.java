package com.example.societysim;

import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * An improved tooltip that can be rendered on the screen.
 * Contains text lines and styling information.
 * Updated for better text alignment and positioning.
 */
public class Tooltip {
    private final List<String> lines = new ArrayList<>();
    private float x, y;
    private Vector4f backgroundColor = new Vector4f(0.0f, 0.0f, 0.0f, 0.8f); // Semi-transparent black
    private Vector4f textColor = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f); // White
    private Vector4f titleColor = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f); // Gold for title
    private float padding = 10.0f;
    private float lineSpacing = 2.0f;

    // Cached dimensions
    private float width = 0;
    private float height = 0;
    private boolean dimensionsDirty = true;

    // Font metrics approximation - adjusted for better precision
    private static final float CHAR_WIDTH = 8.0f; // Average character width
    private static final float LINE_HEIGHT = 20.0f; // Line height
    private static final float MIN_WIDTH = 120.0f; // Minimum tooltip width

    /**
     * Creates a tooltip at the specified position with initial text.
     *
     * @param x    X position
     * @param y    Y position
     * @param text Initial tooltip text (may contain newlines)
     */
    public Tooltip(float x, float y, String text) {
        this.x = x;
        this.y = y;

        if (text != null && !text.isEmpty()) {
            for (String line : text.split("\\n")) {
                lines.add(line);
            }
            dimensionsDirty = true;
        }
    }

    /**
     * Creates an empty tooltip at the specified position.
     *
     * @param x X position
     * @param y Y position
     */
    public Tooltip(float x, float y) {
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
        dimensionsDirty = true;
        return this;
    }

    /**
     * Sets the tooltip position.
     *
     * @param x X position
     * @param y Y position
     * @return this tooltip for method chaining
     */
    public Tooltip setPosition(float x, float y) {
        this.x = x;
        this.y = y;
        return this;
    }

    /**
     * Sets background and text colors.
     *
     * @param backgroundColor Background color
     * @param textColor       Text color
     * @return this tooltip for method chaining
     */
    public Tooltip setColors(Vector4f backgroundColor, Vector4f textColor) {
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
    public Tooltip setTextColor(Vector4f textColor) {
        this.textColor = textColor;
        return this;
    }

    /**
     * Sets the title color.
     *
     * @param titleColor Title color
     * @return this tooltip for method chaining
     */
    public Tooltip setTitleColor(Vector4f titleColor) {
        this.titleColor = titleColor;
        return this;
    }

    /**
     * Sets the padding around text.
     *
     * @param padding Padding in pixels
     * @return this tooltip for method chaining
     */
    public Tooltip setPadding(float padding) {
        this.padding = padding;
        dimensionsDirty = true;
        return this;
    }

    /**
     * Sets the line spacing between text lines.
     *
     * @param lineSpacing Spacing in pixels
     * @return this tooltip for method chaining
     */
    public Tooltip setLineSpacing(float lineSpacing) {
        this.lineSpacing = lineSpacing;
        dimensionsDirty = true;
        return this;
    }

    /**
     * Gets all text lines in this tooltip.
     *
     * @return the list of text lines
     */
    public List<String> getLines() {
        return new ArrayList<>(lines);
    }

    /**
     * Gets the x-coordinate of this tooltip.
     *
     * @return the x-coordinate
     */
    public float getX() {
        return x;
    }

    /**
     * Gets the y-coordinate of this tooltip.
     *
     * @return the y-coordinate
     */
    public float getY() {
        return y;
    }

    /**
     * Gets the width of this tooltip.
     *
     * @return the width in pixels
     */
    public float getWidth() {
        if (dimensionsDirty) {
            calculateDimensions();
        }
        return width;
    }

    /**
     * Gets the height of this tooltip.
     *
     * @return the height in pixels
     */
    public float getHeight() {
        if (dimensionsDirty) {
            calculateDimensions();
        }
        return height;
    }

    /**
     * Gets the background color of this tooltip.
     *
     * @return the background color
     */
    public Vector4f getBackgroundColor() {
        return backgroundColor;
    }

    /**
     * Gets the text color of this tooltip.
     *
     * @return the text color
     */
    public Vector4f getTextColor() {
        return textColor;
    }

    /**
     * Gets the title color of this tooltip.
     *
     * @return the title color
     */
    public Vector4f getTitleColor() {
        return titleColor;
    }

    /**
     * Gets the padding of this tooltip.
     *
     * @return the padding in pixels
     */
    public float getPadding() {
        return padding;
    }

    /**
     * Gets the line spacing of this tooltip.
     *
     * @return the line spacing in pixels
     */
    public float getLineSpacing() {
        return lineSpacing;
    }

    /**
     * Calculates the dimensions of this tooltip based on its content.
     */
    private void calculateDimensions() {
        if (lines.isEmpty()) {
            width = 0;
            height = 0;
            dimensionsDirty = false;
            return;
        }

        // Calculate width based on longest line
        float maxLineWidth = MIN_WIDTH / CHAR_WIDTH; // Start with minimum width in characters
        for (String line : lines) {
            float lineWidth = line.length();
            maxLineWidth = Math.max(maxLineWidth, lineWidth);
        }

        // Apply a small multiplier for variable-width fonts
        float widthMultiplier = 0.8f; // Adjust based on actual font metrics

        // Set dimensions with padding
        width = Math.max(MIN_WIDTH, maxLineWidth * CHAR_WIDTH * widthMultiplier + padding * 2);
        height = lines.size() * LINE_HEIGHT + (lines.size() - 1) * lineSpacing + padding * 2;

        dimensionsDirty = false;
    }
}