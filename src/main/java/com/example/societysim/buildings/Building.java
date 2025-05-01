package com.example.societysim.buildings;

import com.example.societysim.Tickable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Building implements Tickable {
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
}
