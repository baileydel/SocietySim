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
public class FarmingBehavior implements Behavior {
    private static final int AGGRESSIVE_HARVEST_PRIORITY = 95;
    private static final int AGGRESSIVE_PLANT_PRIORITY   = 90;
    private static final int HARVEST_PRIORITY            = 90;
    private static final int PLANT_PRIORITY              = 90;

    @Override
    public boolean shouldExecute(Entity entity) {
        if (!(entity instanceof Villager)) return false;
        Villager villager = (Villager) entity;
        return "Farmer".equals(villager.getRole());
    }

    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();
        if (!(entity instanceof Villager)) return tasks;
        Villager villager = (Villager) entity;

        // Check farms in the village's sub-areas (where farms are located)
        // Aggressive: first harvest any ready crops
        for (com.example.societysim.world.Area area : villager.getHome().getSubAreas()) {
            if (area instanceof Farm) {
                Farm farm = (Farm) area;
                if (farm.hasProduceReady()) {
                    try {
                        Task t = new HarvestTask(villager, farm);
                        tasks.add(new TaskWithPriority(t, AGGRESSIVE_HARVEST_PRIORITY));
                        return tasks;
                    } catch (Exception ignored) {
                        System.out.println("FarmingBehavior: Failed to create harvest task - " + ignored.getMessage());
                    }
                }
            }
        }

        // Aggressive: then plant if possible
        for (com.example.societysim.world.Area area : villager.getHome().getSubAreas()) {
            if (area instanceof Farm) {
                Farm farm = (Farm) area;
                if (farm.canPlant()) {
                    try {
                        Item seed = farm.getCropType().getSeedItem();
                        int needed = farm.getCropType().getSeedsPerBatch();
                        if (villager.getInventory().getCount(seed) >= needed) {
                            Task t = new PlantTask(villager, farm);
                            tasks.add(new TaskWithPriority(t, AGGRESSIVE_PLANT_PRIORITY));
                            return tasks;
                        }
                    } catch (Exception ignored) {
                        System.out.println("FarmingBehavior: Failed to create plant task - " + ignored.getMessage());
                    }
                }
            }
        }

        // Normal: harvest all ready crops
        for (com.example.societysim.world.Area area : villager.getHome().getSubAreas()) {
            if (area instanceof Farm) {
                Farm farm = (Farm) area;
                if (farm.hasProduceReady()) {
                    try {
                        Task t = new HarvestTask(villager, farm);
                        tasks.add(new TaskWithPriority(t, HARVEST_PRIORITY));
                    } catch (Exception ignored) {
                        System.out.println("FarmingBehavior: Failed to create harvest task - " + ignored.getMessage());
                    }
                }
            }
        }

        // Normal: plant on empty farms
        for (com.example.societysim.world.Area area : villager.getHome().getSubAreas()) {
            if (area instanceof Farm) {
                Farm farm = (Farm) area;
                if (farm.canPlant()) {
                    try {
                        Task t = new PlantTask(villager, farm);
                        tasks.add(new TaskWithPriority(t, PLANT_PRIORITY));
                    } catch (Exception ignored) {
                        System.out.println("FarmingBehavior: Failed to create plant task - " + ignored.getMessage());
                    }
                }
            }
        }

        return tasks;
    }

    @Override
    public String getName() {
        return "Farming";
    }
}