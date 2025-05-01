package com.example.societysim.rendering;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;

/**
 * Interface for the game engine that handles game state and actions.
 * This provides a clean interface for input handlers to interact with
 * the game without direct dependencies on implementation details.
 */
public interface GameEngine {
    
    /**
     * Resets all selection states (villager, building, village).
     */
    void resetSelection();
    
    /**
     * Selects a villager.
     * 
     * @param villager the villager to select
     */
    void selectVillager(Villager villager);
    
    /**
     * Selects a building.
     * 
     * @param building the building to select
     */
    void selectBuilding(Building building);
    
    /**
     * Selects a village.
     * 
     * @param village the village to select
     */
    void selectVillage(Village village);
    
    /**
     * Gets the currently selected building.
     * 
     * @return the selected building, or null if none
     */
    Building getSelectedBuilding();
    
    /**
     * Gets the currently selected villager.
     * 
     * @return the selected villager, or null if none
     */
    Villager getSelectedVillager();
    
    /**
     * Gets the currently selected village.
     * 
     * @return the selected village, or null if none
     */
    Village getSelectedVillage();
    
    /**
     * Checks if a farm is currently selected.
     * 
     * @return true if a farm is selected
     */
    boolean hasSelectedFarm();
    
    /**
     * Cycles through farm task modes.
     */
    void cycleFarmTaskMode();
    
    /**
     * Assigns farmers to work at a farm.
     * 
     * @param farm the farm to assign farmers to
     */
    void assignFarmersToFarm(Farm farm);
    
    /**
     * Sends workers to a building.
     * 
     * @param building the building to send workers to
     */
    void sendWorkersToBuilding(Building building);
}