// src/main/java/com/example/societysim/ai/behaviors/ObtainFoodBehavior.java
package com.example.societysim.ai.behaviors;

import com.example.societysim.ai.Behavior;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.items.*;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.tasks.CookingTask;
import com.example.societysim.tasks.EatTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;

/**
 * A high-priority behavior that makes any hungry villager first try to cook,
 * and if that’s not possible, fall back to eating available food.
 */
public class ObtainFoodBehavior implements Behavior {
    private static final double HUNGER_THRESHOLD = 20.0; // Lowered from 50 to trigger earlier
    private static final int    FOOD_PRIORITY    = 95;

    @Override
    public boolean shouldExecute(Entity entity) {
        if (!(entity instanceof Villager)) return false;
        boolean shouldExecute = ((Villager) entity).getHunger() >= HUNGER_THRESHOLD;
        if (shouldExecute) {
            System.out.println("ObtainFoodBehavior: Villager hungry (hunger=" + ((Villager) entity).getHunger() + "), looking for food");
        }
        return shouldExecute;
    }

    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {

        Villager v = (Villager) entity;
        List<TaskWithPriority> tasks = new ArrayList<>();

        //Search for fooditem in inventory
        for (ItemStack stack : v.getInventory().getStacks()) {
            Item item = stack.getItem();

            if (item instanceof EatableItem) {
                EatableItem eatableItem = (EatableItem) item;

                try {
                    Task eat = new EatTask(eatableItem);
                    tasks.add(new TaskWithPriority(eat, FOOD_PRIORITY));
                    System.out.println("ObtainFoodBehavior: Created EatTask for " + eatableItem.getDisplayName());
                    return tasks;
                }
                catch (Exception err) {
                    System.err.println("Error creating EatTask: " + err.getMessage());
                }
            }
        }

        // If no food item found, check for buildings to cook in
        // if they have ≥3 wheat, try to cook (reuse CookingTask logic)
        int wheatCount = v.getInventory().getCount(new WheatPlantable().getProduceItem());
        if (wheatCount >= 3) {
            for (Building b : v.getHome().getBuildings()) {
                // Any building can be used for cooking
                try {
                    Task cook = new CookingTask(v, b);
                    tasks.add(new TaskWithPriority(cook, FOOD_PRIORITY));
                    System.out.println("ObtainFoodBehavior: Created CookingTask (has " + wheatCount + " wheat)");
                    return tasks;
                } catch (Exception ignored) { 
                    // Skip this building if cooking task creation fails
                    System.err.println("Error creating CookingTask: " + ignored.getMessage());
                }
            }
        }

        return tasks;
    }

    @Override
    public String getName() {
        return "ObtainFood";
    }
}
