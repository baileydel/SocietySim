// src/main/java/com/example/societysim/Village.java
package com.example.societysim.buildings;

import java.util.ArrayList;
import java.util.List;

import com.example.societysim.ITooltipProvider;
import com.example.societysim.Tickable;
import com.example.societysim.Tooltip;
import com.example.societysim.engine.Camera;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Village implements Tickable, ITooltipProvider {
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


    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        // Convert screen coordinates to world coordinates
        double worldX = camera.screenToWorldX(mouseX);
        double worldY = camera.screenToWorldY(mouseY);

        // Check if within village bounds but not inside any building
        boolean insideVillage = worldX >= x && worldX <= x + size &&
                worldY >= y && worldY <= y + size;

        if (!insideVillage) return false;

        // Check if mouse is over any building in the village
        for (Building building : buildings) {
            if (building.isMouseOver(mouseX, mouseY, camera)) {
                return false; // Let the building handle the tooltip
            }
        }

        return true; // Inside village but not inside any building
    }

    /**
     * ITooltipProvider implementation:
     * Create a tooltip for this village.
     */

    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Basic village info
        tooltip.addLine(name);
        tooltip.addLine("Population: " + population);
        tooltip.addLine("Buildings: " + buildings.size());
        tooltip.addLine(String.format("Size: %.0f", size));

        return tooltip;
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
