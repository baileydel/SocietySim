package com.example.societysim.tasks;


import com.example.societysim.IPlantable;
import com.example.societysim.Item;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Villager;

/**
 * A task for planting seeds in a farm.
 * The villager must have the required seeds in their inventory
 * and must be physically present at the farm location.
 */
public class PlantTask extends LocationalTask {
    private static final int PLANT_DURATION = 100; // ticks to complete planting

    private final Villager actor;
    private final Farm farm;
    private final int batchesToPlant;
    private boolean seedsRemoved = false;
    private boolean plantingComplete = false;

    /**
     * Creates a task for planting seeds in a farm.
     * Seeds are only removed from inventory when the task starts progressing,
     * which requires the villager to be at the farm location.
     *
     * @param actor the villager performing the planting
     * @param farm the farm to plant in
     * @param batches number of batches to plant
     * @throws IllegalStateException if the actor lacks required seeds or farm can't be planted
     */
    public PlantTask(Villager actor, Farm farm, int batches) {
        super("Planting Seeds", PLANT_DURATION, farm);

        if (batches <= 0) {
            throw new IllegalArgumentException("Must plant at least one batch");
        }

        this.actor = actor;
        this.farm = farm;
        this.batchesToPlant = batches;

        // Validate farm can be planted
        if (!farm.canPlant()) {
            throw new IllegalStateException("Farm is not ready for planting");
        }

        // Validate actor has enough seeds (but don't remove them yet!)
        IPlantable cropType = farm.getCropType();
        Item seedItem = cropType.getSeedItem();
        int seedsNeeded = cropType.getSeedsPerBatch() * batches;

        if (actor.getInventory().getCount(seedItem) < seedsNeeded) {
            throw new IllegalStateException(
                    "Not enough " + seedItem.getDisplayName() +
                            " to plant (need " + seedsNeeded + ")"
            );
        }
    }

    /**
     * Creates a task for planting a single batch of seeds.
     */
    public PlantTask(Villager actor, Farm farm) {
        this(actor, farm, 1);
    }

    @Override
    public void tick() {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(actor)) {
            return; // Don't progress the task if not at the farm
        }

        // When we first start working (and are at the location), remove seeds
        if (!seedsRemoved && progress == 0) {
            IPlantable cropType = farm.getCropType();
            Item seedItem = cropType.getSeedItem();
            int seedsNeeded = cropType.getSeedsPerBatch() * batchesToPlant;

            int removed = actor.getInventory().remove(seedItem, seedsNeeded);
            if (removed < seedsNeeded) {
                // This shouldn't happen if we validated properly in constructor,
                // but return seeds and interrupt task if it does
                actor.getInventory().add(seedItem, removed);
                interrupt();
                return;
            }

            seedsRemoved = true;
        }

        // Progress the task (only if we're at the location and have removed seeds)
        if (seedsRemoved) {
            super.tick();
        }

        // When task completes, plant the seeds
        if (isComplete() && !plantingComplete) {
            farm.plant(batchesToPlant);
            plantingComplete = true;
        }
    }

    @Override
    public void interrupt() {
        // If seeds were removed but planting wasn't completed,
        // return the seeds to the inventory
        if (seedsRemoved && !plantingComplete) {
            IPlantable cropType = farm.getCropType();
            Item seedItem = cropType.getSeedItem();
            int seedsNeeded = cropType.getSeedsPerBatch() * batchesToPlant;

            // Return seeds to inventory
            actor.getInventory().add(seedItem, seedsNeeded);
        }

        super.interrupt();
    }
}