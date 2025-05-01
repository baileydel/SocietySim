package com.example.societysim.rendering;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages the game world state, including villages, buildings, and entities.
 */
public class GameWorld {
    private final List<Village> villages = new ArrayList<>();
    private final List<Villager> villagers = new ArrayList<>();
    
    /**
     * Creates a new, empty game world.
     */
    public GameWorld() {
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
}