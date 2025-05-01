package com.example.societysim.buildings;

import com.example.societysim.ITooltipProvider;
import com.example.societysim.Tickable;
import com.example.societysim.Tooltip;
import com.example.societysim.engine.Camera;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Building implements Tickable, ITooltipProvider {
    private final String name;
    private final double x, y, width, height;

    public Building(String name, double x, double y, double width, double height) {
        this.name   = name;
        this.x      = x;
        this.y      = y;
        this.width  = width;
        this.height = height;
    }

    @Override
    public void tick() {
        // default: static
    }

    public String getName() {
        return name;
    }

    public void render(GraphicsContext gc) {
        gc.setFill(Color.DARKGRAY);
        gc.fillRect(x, y, width, height);
        gc.setStroke(Color.WHITE);
        gc.strokeRect(x, y, width, height);
        gc.setFill(Color.WHITE);
        gc.fillText(name, x + 5, y + height / 2);
    }

    // ——— Accessors for farm-overlay ———
    public double getX()      { return x; }
    public double getY()      { return y; }
    public double getWidth()  { return width; }
    public double getHeight() { return height; }

    /**
     * ITooltipProvider implementation:
     * Check if mouse is over this building.
     */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        // Convert screen coordinates to world coordinates
        double worldX = camera.screenToWorldX(mouseX);
        double worldY = camera.screenToWorldY(mouseY);

        // Check if the point is inside the building rectangle
        return worldX >= x && worldX <= x + width &&
                worldY >= y && worldY <= y + height;
    }

    /**
     * ITooltipProvider implementation:
     * Create a tooltip for this building.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Basic building info
        tooltip.addLine(name);
        tooltip.addLine(String.format("Size: %.0fx%.0f", width, height));

        return tooltip;
    }
}