package com.example.societysim.world;

import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.items.ItemStack;
import com.example.societysim.items.WheatPlantable;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.FarmerJob;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Manages the game world state, including villages, buildings, entities, and natural resources.
 * Updated to support trees and stones.
 */
public class GameWorld {
    private final List<Village> villages = new ArrayList<>();
    private final List<Villager> villagers = new ArrayList<>();
    private SimulationEngine engine;
    private final Random random = new Random();

    private CalendarSystem calendar;

    // Add WorldObjectManager for trees, stones, and other natural resources
    private WorldObjectManager worldObjectManager;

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
     * Creates the initial game world with a single village, one building, one farm, and one villager.
     * Now also generates trees and stones.
     */
    public void createInitialWorld() {
        if (engine == null) {
            throw new IllegalStateException("Simulation engine must be set before creating initial world");
        }

        // Create a single village
        createMainVillage(300, 80);

        // Initialize the world object manager
        worldObjectManager = new WorldObjectManager(this);
        worldObjectManager.initialize(engine);
    }

    /**
     * Creates the main village with one building, one farm, and one villager.
     */
    private void createMainVillage(float x, float y) {
        // Create a village
        Village village = new Village("Village A", x, y, 200, 10);
        addVillage(village);
        village.setGameWorld(this);
        engine.registerSystem(village);

        // Add a single house building
        float houseOffsetX = 20 + random.nextFloat() * 160;
        float houseOffsetY = 20 + random.nextFloat() * 160;
        Building house = new Building("House", village.getX() + houseOffsetX, village.getY() + houseOffsetY, 30, 30);
        village.addBuilding(house);
        engine.registerSystem(house);

        // Add a single farm
        float farmOffsetX = 20 + random.nextFloat() * 160;
        float farmOffsetY = 20 + random.nextFloat() * 160;
        Farm farm = new Farm(village.getX() + farmOffsetX, village.getY() + farmOffsetY, 40, 40, new WheatPlantable());
        village.addBuilding(farm);
        engine.registerSystem(farm);

        // Add a single villager with the Farmer role
        Villager villager = new Villager(village, 8);
        villager.setJob(new FarmerJob(village));

        // Give the villager some wheat seeds to start with
        villager.getInventory().add(new ItemStack(new WheatPlantable().getSeedItem(), 5));

        // Add the villager to the world and register with the engine
        addVillager(villager);
        engine.registerSystem(villager);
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
     * Gets all trees in the world.
     *
     * @return a list of all trees in the world
     */
    public List<Tree> getTrees() {
        return worldObjectManager != null ? worldObjectManager.getTrees() : new ArrayList<>();
    }

    /**
     * Gets all stones in the world.
     *
     * @return a list of all stones in the world
     */
    public List<Stone> getStones() {
        return worldObjectManager != null ? worldObjectManager.getStones() : new ArrayList<>();
    }

    /**
     * Gets the world object manager that handles natural resources.
     *
     * @return the world object manager
     */
    public WorldObjectManager getWorldObjectManager() {
        return worldObjectManager;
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
     * Sets the calendar system for time tracking.
     *
     * @param calendar the calendar system
     */
    public void setCalendar(CalendarSystem calendar) {
        this.calendar = calendar;
    }

    /**
     * Gets the calendar system.
     *
     * @return the calendar system
     */
    public CalendarSystem getCalendar() {
        return calendar;
    }

    /**
     * Gets the simulation engine.
     *
     * @return the simulation engine
     */
    public SimulationEngine getSimulationEngine() {
        return engine;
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
     * Finds a building at the specified position.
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
     * Finds a tree at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the tree at the specified position, or null if none
     */
    public Tree findTreeAt(float x, float y) {
        return worldObjectManager != null ? worldObjectManager.findTreeAt(x, y) : null;
    }

    /**
     * Finds a stone at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the stone at the specified position, or null if none
     */
    public Stone findStoneAt(float x, float y) {
        return worldObjectManager != null ? worldObjectManager.findStoneAt(x, y) : null;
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
            if (x >= village.getX() && x <= village.getX() + village.getSizeF() &&
                    y >= village.getY() && y <= village.getY() + village.getSizeF()) {
                return village;
            }
        }
        return null;
    }
}