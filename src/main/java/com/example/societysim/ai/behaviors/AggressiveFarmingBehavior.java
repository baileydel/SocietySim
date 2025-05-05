package com.example.societysim.ai.behaviors;

import com.example.societysim.items.Item;
import com.example.societysim.ai.Behavior;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.tasks.HarvestTask;
import com.example.societysim.tasks.PlantTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;

/**
 * A more aggressive behavior that ensures farmers always have farm tasks to perform.
 * This behavior will actively seek out farms and generate tasks with high priorities,
 * regardless of the time of day or other conditions.
 */
public class AggressiveFarmingBehavior implements Behavior {
    // Very high priorities to ensure these tasks are always chosen
    private static final int HARVEST_PRIORITY = 85;
    private static final int PLANT_PRIORITY = 80;

    @Override
    public boolean shouldExecute(Entity entity) {
        // Only farmers should execute this behavior
        if (!(entity instanceof Villager)) {
            return false;
        }

        Villager villager = (Villager) entity;
        return "Farmer".equals(villager.getRole());
    }

    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();

        if (!(entity instanceof Villager)) {
            return tasks;
        }

        Villager villager = (Villager) entity;

        // Find any farm, regardless of state
        for (Building building : villager.getHome().getBuildings()) {
            if (building instanceof Farm) {
                Farm farm = (Farm) building;

                // First priority: harvest ready crops
                if (farm.hasProduceReady()) {
                    try {
                        Task harvestTask = new HarvestTask(villager, farm);
                        tasks.add(new TaskWithPriority(harvestTask, HARVEST_PRIORITY));
                        return tasks; // Return immediately with the harvest task
                    } catch (Exception e) {
                        // Skip if error, try other farms
                    }
                }

                // Second priority: plant if empty farm
                if (farm.canPlant()) {
                    try {
                        // Check if villager has seeds
                        Item seedItem = farm.getCropType().getSeedItem();
                        int seedsNeeded = farm.getCropType().getSeedsPerBatch();

                        if (villager.getInventory().getCount(seedItem) >= seedsNeeded) {
                            Task plantTask = new PlantTask(villager, farm);
                            tasks.add(new TaskWithPriority(plantTask, PLANT_PRIORITY));
                            return tasks; // Return immediately with the plant task
                        }
                    } catch (Exception e) {
                        // Skip if error, try other farms
                    }
                }
            }
        }

        return tasks;
    }

    @Override
    public String getName() {
        return "Aggressive Farming";
    }
}