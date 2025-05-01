package com.example.societysim.buildings;

import java.util.ArrayList;
import java.util.List;

import com.example.societysim.Tickable;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.JobManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Village implements Tickable {
    private final String name;
    private final double x, y, size;
    private int population;
    private final List<Building> buildings = new ArrayList<>();
    private final List<Villager> villagers = new ArrayList<>();
    private final JobManager jobManager;

    public Village(String name, double x, double y, double size, int initialPopulation) {
        this.name       = name;
        this.x          = x;
        this.y          = y;
        this.size       = size;
        this.population = initialPopulation;

        // Create job manager for this village
        this.jobManager = new JobManager(this);
    }

    /** Add any building (Farm, House, etc.) here. */
    public void addBuilding(Building b) {
        buildings.add(b);
    }

    /** Expose buildings for GameApp to render & click on. */
    public List<Building> getBuildings() {
        return buildings;
    }

    /**
     * Adds a villager to this village.
     *
     * @param villager the villager to add
     */
    public void addVillager(Villager villager) {
        if (!villagers.contains(villager)) {
            villagers.add(villager);
        }
    }

    /**
     * Removes a villager from this village.
     *
     * @param villager the villager to remove
     * @return true if the villager was removed
     */
    public boolean removeVillager(Villager villager) {
        return villagers.remove(villager);
    }

    /**
     * Gets all villagers in this village.
     *
     * @return list of villagers
     */
    public List<Villager> getVillagers() {
        return new ArrayList<>(villagers);
    }

    /**
     * Gets the job manager for this village.
     *
     * @return the job manager
     */
    public JobManager getJobManager() {
        return jobManager;
    }

    @Override
    public void tick() {
        // Tick the job manager
        jobManager.tick();

        // Tick buildings
        for (Building b : buildings) {
            b.tick();
        }

        // Legacy population growth (will be replaced by proper demographic system)
        population++;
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