package com.example.societysim;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.entity.Villager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Manages the game world state, including villages, buildings, and entities.
 * Updated to support infinite world size but with a single village.
 */
public class GameWorld {
    private final List<Village> villages = new ArrayList<>();
    private final List<Villager> villagers = new ArrayList<>();
    private SimulationEngine engine;
    private final Random random = new Random();

    /**
     * Creates a new, empty game world.
     */
    public GameWorld() {
    }

    /**
     * Sets the simulation engine for registering systems.
     * Must be called before createInitialWorld().
     *
     * @param engine the simulation engine
     */
    public void setSimulationEngine(SimulationEngine engine) {
        this.engine = engine;
    }

    /**
     * Creates the initial game world with a single village, buildings, and villagers.
     */
    public void createInitialWorld() {
        if (engine == null) {
            throw new IllegalStateException("Simulation engine must be set before creating initial world");
        }

        // Create a single village
        createMainVillage(300, 80);
    }

    /**
     * Creates the main village with more buildings and villagers.
     */
    private void createMainVillage(float x, float y) {
        // Create a village
        Village village = new Village("Village A", x, y, 200, 100);
        addVillage(village);
        engine.registerSystem(village);

        // Add buildings - houses
        for (int i = 0; i < 5; i++) {
            float offsetX = 20 + random.nextFloat() * 160;
            float offsetY = 20 + random.nextFloat() * 160;
            Building house = new Building("House", village.getX() + offsetX, village.getY() + offsetY, 30, 30);
            village.addBuilding(house);
            engine.registerSystem(house);
        }

        // Add farms
        for (int i = 0; i < 3; i++) {
            float offsetX = 20 + random.nextFloat() * 160;
            float offsetY = 20 + random.nextFloat() * 160;
            Farm farm = new Farm(village.getX() + offsetX, village.getY() + offsetY, 40, 40, new WheatPlantable());
            village.addBuilding(farm);
            engine.registerSystem(farm);
        }

        // Add villagers - with different roles
        for (int i = 0; i < 100; i++) {
            Villager villager = new Villager(village, 8);
            // Assign different roles - 70% farmers, 30% bakers
            if (random.nextFloat() < 0.7f) {
                villager.setRole("Farmer");
            } else {
                villager.setRole("Baker");
            }
            villager.getInventory().add(new ItemStack(new WheatPlantable().getSeedItem(), 5));
            addVillager(villager);
            engine.registerSystem(villager);
        }
    }

    /**
     * Adds a village to the game world.
     *
     * @param village the village to add
     */
    public void addVillage(Village village) {
        villages.add(village);
    }

    /**
     * Adds a villager to the game world.
     *
     * @param villager the villager to add
     */
    public void addVillager(Villager villager) {
        villagers.add(villager);
    }

    /**
     * Gets all villages in the world.
     *
     * @return an unmodifiable list of villages
     */
    public List<Village> getVillages() {
        return new ArrayList<>(villages);
    }

    /**
     * Gets all villagers in the world.
     *
     * @return an unmodifiable list of villagers
     */
    public List<Villager> getVillagers() {
        return new ArrayList<>(villagers);
    }

    /**
     * Removes dead villagers from the world.
     */
    public void removeDeadVillagers() {
        villagers.removeIf(v -> !v.isAlive());
    }

    /**
     * Gets all buildings across all villages.
     *
     * @return a list of all buildings in the world
     */
    public List<Building> getAllBuildings() {
        return villages.stream()
                .flatMap(v -> v.getBuildings().stream())
                .collect(Collectors.toList());
    }

    /**
     * Finds a villager by ID.
     *
     * @param id the villager ID
     * @return the villager, or null if not found
     */
    public Villager findVillagerById(long id) {
        for (Villager villager : villagers) {
            if (villager.getId() == id) {
                return villager;
            }
        }
        return null;
    }

    /**
     * Finds a building by position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the building at the specified position, or null if none
     */
    public Building findBuildingAt(float x, float y) {
        for (Village village : villages) {
            for (Building building : village.getBuildings()) {
                if (x >= building.getX() && x <= building.getX() + building.getWidth() &&
                        y >= building.getY() && y <= building.getY() + building.getHeight()) {
                    return building;
                }
            }
        }
        return null;
    }

    /**
     * Finds a village by position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the village at the specified position, or null if none
     */
    public Village findVillageAt(float x, float y) {
        for (Village village : villages) {
            if (x >= village.getX() && x <= village.getX() + village.getSize() &&
                    y >= village.getY() && y <= village.getY() + village.getSize()) {
                return village;
            }
        }
        return null;
    }

    /**
     * Generates a village at the specified location.
     * Can be used to create new villages on demand during gameplay.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the created village
     */
    public Village generateVillageAt(float x, float y) {
        String name = "New Village " + villages.size();
        float size = 100 + random.nextFloat() * 100;
        int population = 20 + random.nextInt(30);

        Village village = new Village(name, x, y, size, population);
        addVillage(village);
        engine.registerSystem(village);

        // Add some basic buildings
        float buildingSize = 20 + random.nextFloat() * 20;
        Building house = new Building("House", x + size/4, y + size/4, buildingSize, buildingSize);
        village.addBuilding(house);
        engine.registerSystem(house);

        Farm farm = new Farm(x + size/2, y + size/2, buildingSize * 1.5f, buildingSize * 1.5f, new WheatPlantable());
        village.addBuilding(farm);
        engine.registerSystem(farm);

        // Add villagers
        for (int i = 0; i < population/2; i++) {
            Villager villager = new Villager(village, 8);
            villager.setRole(random.nextFloat() < 0.7 ? "Farmer" : "Baker");
            villager.getInventory().add(new ItemStack(new WheatPlantable().getSeedItem(), 3));
            addVillager(villager);
            engine.registerSystem(villager);
        }

        return village;
    }
}