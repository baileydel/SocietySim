package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.items.Item;
import com.example.societysim.items.ItemStack;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.items.Items;

import java.util.Arrays;
import java.util.List;

/**
 * A task for cooking bread from wheat.
 * Updated to work with any Entity type that has an inventory.
 */
public class CookingTask extends ProducingTask {
    private static final int DURATION = 200;
    private static final int WHEAT_REQUIRED = 3;

    /**
     * Creates a new cooking task.
     *
     * @param entity the entity performing the cooking
     * @param site the building where cooking will occur
     */
    public CookingTask(Entity entity, Building site) {
        super(
                "Cooking Bread",
                DURATION,
                site,
                Arrays.asList(
                        new ItemStack(new Item("wheat", "Wheat"), WHEAT_REQUIRED)
                )
        );

        // Set the entity that will perform this task
        setAssignedEntity(entity);
    }

    /**
     * Legacy constructor for backward compatibility with Villager-specific code.
     *
     * @param villager the villager performing the cooking
     * @param site the building where cooking will occur
     */
    public CookingTask(Villager villager, Building site) {
        this((Entity)villager, site);
    }

    @Override
    protected ItemStack getOutput() {
        return new ItemStack(Items.BREAD, 1);
    }

    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory with enough wheat
        if (entity.getInventory() == null) {
            return false;
        }

        Item wheat = new Item("wheat", "Wheat");
        return entity.getInventory().getCount(wheat) >= WHEAT_REQUIRED;
    }
}