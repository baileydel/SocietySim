package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.items.ItemStack;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Inventory;

import java.util.List;

/**
 * A Task which, once started, immediately consumes its input items,
 * then after its duration yields one output ItemStack into the actor's inventory.
 * Updated to work with any Entity type that has an inventory.
 */
public abstract class ProducingTask extends LocationalTask {
    private boolean produced = false;
    private final List<ItemStack> inputs;

    /**
     * @param name        human-readable name (e.g. "Cooking Bread")
     * @param duration    ticks required to complete
     * @param requiredAt  building where the task must be performed (non-null)
     * @param inputs      list of items & counts to consume at the start
     */
    public ProducingTask(
            String name,
            int duration,
            Building requiredAt,
            List<ItemStack> inputs
    ) {
        super(name, duration, requiredAt);
        this.inputs = inputs;
    }

    @Override
    public boolean canPerform(Entity entity) {
        // Check if entity has all required inputs
        Inventory inventory = entity.getInventory();
        if (inventory == null) return false;

        for (ItemStack cost : inputs) {
            int available = inventory.getCount(cost.getItem());
            if (available < cost.getCount()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void perform(Entity entity) {
        // On first perform, consume inputs
        if (progress == 0) {
            Inventory inventory = entity.getInventory();
            if (inventory != null) {
                // Consume each input
                for (ItemStack cost : inputs) {
                    inventory.remove(cost.getItem(), cost.getCount());
                }
            }
        }

        // Normal task progression
        super.perform(entity);

        // Once duration reached, add the output exactly once
        if (isComplete() && !produced && entity.getInventory() != null) {
            entity.getInventory().add(getOutput());
            produced = true;
        }
    }

    /**
     * @return the single ItemStack to add when this task finishes
     */
    protected abstract ItemStack getOutput();
}