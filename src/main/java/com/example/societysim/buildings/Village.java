// src/main/java/com/example/societysim/Village.java
package com.example.societysim.buildings;

import java.util.ArrayList;
import java.util.List;

import com.example.societysim.Tickable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Village implements Tickable {
    private final String name;
    private final double x, y, size;
    private int population;
    private final List<Building> buildings = new ArrayList<>();

    public Village(String name, double x, double y, double size, int initialPopulation) {
        this.name       = name;
        this.x          = x;
        this.y          = y;
        this.size       = size;
        this.population = initialPopulation;
    }

    /** Add any building (Farm, House, etc.) here. */
    public void addBuilding(Building b) {
        buildings.add(b);
    }

    /** Expose buildings for GameApp to render & click on. */
    public List<Building> getBuildings() {
        return buildings;
    }

    @Override
    public void tick() {
        population++;                    // legacy growth
        for (Building b : buildings) {
            b.tick();                   // farms & others update too
        }
    }

    public void render(GraphicsContext gc) {
        // Draw village square
        gc.setFill(Color.web("#333333"));
        gc.fillRect(x, y, size, size);
        gc.setStroke(Color.WHITE);
        gc.strokeRect(x, y, size, size);
        gc.setFill(Color.WHITE);
        gc.fillText(name, x + 10, y + 20);

        // Draw buildings inside
        for (Building b : buildings) {
            b.render(gc);
        }
    }

    // getters for GameApp
    public String getName() { return name; }
    public double getX()    { return x; }
    public double getY()    { return y; }
    public double getSize() { return size; }
    public int    getPopulation() { return population; }
}
