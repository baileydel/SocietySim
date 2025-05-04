package com.example.societysim.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * A simplified tooltip that only contains text content.
 * No rendering-specific properties are stored.
 */
public class Tooltip {
    private final List<String> lines = new ArrayList<>();
    private float x, y;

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
}