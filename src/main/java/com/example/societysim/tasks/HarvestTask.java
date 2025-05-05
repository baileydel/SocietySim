package com.example.societysim.tasks;

import com.example.societysim.ItemStack;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

/**
 * A task for harvesting produce and seeds from a farm.
 * The entity must be physically present at the farm location
 * for the duration of the task.
 * Updated to work with any Entity type.
 */
public class HarvestTask extends LocationalTask {
    private static final int HARVEST_DURATION = 80; // ticks to complete harvesting

    private final Farm farm;
    private final int batchesToHarvest;
    private boolean harvestStarted = false;
    private boolean harvestComplete = false;

    /**
     * Creates a task for harvesting produce from a farm.
     * The task will only progress when the entity is at the farm location.
     *
     * @param villager the villager performing the harvesting (kept for backward compatibility)
     * @param farm the farm to harvest from
     * @param batches number of batches to harvest
     * @throws IllegalStateException if the farm has no produce to harvest
     */
    public HarvestTask(Villager villager, Farm farm, int batches) {
        super("Harvesting Crops", HARVEST_DURATION, farm);

        if (batches <= 0) {
            throw new IllegalArgumentException("Must harvest at least one batch");
        }

        this.farm = farm;
        this.batchesToHarvest = batches;
        setAssignedEntity(villager);

        // Validate farm has produce to harvest
        if (!farm.hasProduceReady()) {
            throw new IllegalStateException("Farm has no produce ready to harvest");
        }
    }

    /**
     * Creates a task for harvesting a single batch of produce.
     */
    public HarvestTask(Villager villager, Farm farm) {
        this(villager, farm, 1);
    }

    @Override
    public void perform(Entity entity) {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(entity)) {
            // If entity has movement capability, move to farm
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                float farmCenterX = farm.getX() + farm.getWidth() / 2;
                float farmCenterY = farm.getY() + farm.getHeight() / 2;
                villager.moveTo(farmCenterX, farmCenterY);
            }
            return; // Don't progress the task if not at the farm
        }

        // Mark that we've started harvesting when we're at location
        if (!harvestStarted && progress == 0) {
            harvestStarted = true;
        }

        // Progress the task only if we're at the location
        if (harvestStarted) {
            super.perform(entity);
        }

        // When task completes, harvest the produce and seeds
        if (isComplete() && !harvestComplete) {
            // Harvest produce
            ItemStack produce = farm.harvestProduce(batchesToHarvest);
            if (produce != null && entity.getInventory() != null) {
                entity.getInventory().add(produce);

                // Also harvest seeds
                ItemStack seeds = farm.harvestSeeds(batchesToHarvest);
                if (seeds != null) {
                    entity.getInventory().add(seeds);
                }
            }

            harvestComplete = true;
        }
    }

    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory to harvest
        if (entity.getInventory() == null) {
            return false;
        }

        // Farm must have produce ready
        return farm.hasProduceReady();
    }
}