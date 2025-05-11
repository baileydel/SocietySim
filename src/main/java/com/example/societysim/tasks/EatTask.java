package com.example.societysim.tasks;

import com.example.societysim.items.EatableItem;
import com.example.societysim.items.Item;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

/**
 * A simple task for consuming food.
 * This is an example of how to implement a basic task using the new system.
 */
public class EatTask extends Task {
    private static final int EATING_DURATION = 40; // ticks to complete eating
    private final EatableItem foodItem;
    private boolean foodConsumed = false;
    
    /**
     * Creates a new eating task.
     *
     * @param foodItem the food item to consume
     */
    public EatTask(EatableItem foodItem) {
        super("Eating " + foodItem.getDisplayName(), EATING_DURATION);
        this.foodItem = foodItem;
    }
    
    @Override
    public void perform(Entity entity) {
        // Remove food from inventory at start of task
        if (progress == 0 && !foodConsumed) {
            int removed = entity.getInventory().remove(foodItem, 1);
            if (removed < 1) {
                // No food to consume
                interrupt();
                return;
            }
            foodConsumed = true;
        }
        
        // Normal progress
        super.perform(entity);
        
        // Apply effects when task completes
        if (isComplete() && foodConsumed && entity instanceof Villager) {
            // Apply food effects if entity is a villager
            Villager villager = (Villager) entity;
            villager.reduceHunger(foodItem.getNutritionValue()); // Standard food value
        }
    }
    
    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory with the food item
        return entity.getInventory() != null && 
               entity.getInventory().getCount(foodItem) > 0;
    }
}