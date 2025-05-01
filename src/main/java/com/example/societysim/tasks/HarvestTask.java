package com.example.societysim.tasks;


import com.example.societysim.ItemStack;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Villager;

/**
 * A task for harvesting produce and seeds from a farm.
 * The villager must be physically present at the farm location
 * for the duration of the task.
 */
public class HarvestTask extends LocationalTask {
    private static final int HARVEST_DURATION = 80; // ticks to complete harvesting

    private final Villager actor;
    private final Farm farm;
    private final int batchesToHarvest;
    private boolean harvestStarted = false;
    private boolean harvestComplete = false;

    /**
     * Creates a task for harvesting produce from a farm.
     * The task will only progress when the villager is at the farm location.
     *
     * @param actor the villager performing the harvesting
     * @param farm the farm to harvest from
     * @param batches number of batches to harvest
     * @throws IllegalStateException if the farm has no produce to harvest
     */
    public HarvestTask(Villager actor, Farm farm, int batches) {
        super("Harvesting Crops", HARVEST_DURATION, farm);

        if (batches <= 0) {
            throw new IllegalArgumentException("Must harvest at least one batch");
        }

        this.actor = actor;
        this.farm = farm;
        this.batchesToHarvest = batches;

        // Validate farm has produce to harvest
        if (!farm.hasProduceReady()) {
            throw new IllegalStateException("Farm has no produce ready to harvest");
        }
    }

    /**
     * Creates a task for harvesting a single batch of produce.
     */
    public HarvestTask(Villager actor, Farm farm) {
        this(actor, farm, 1);
    }

    @Override
    public void tick() {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(actor)) {
            return; // Don't progress the task if not at the farm
        }

        // Mark that we've started harvesting when we're at location
        if (!harvestStarted && progress == 0) {
            harvestStarted = true;
        }

        // Progress the task only if we're at the location
        if (harvestStarted) {
            super.tick();
        }

        // When task completes, harvest the produce and seeds
        if (isComplete() && !harvestComplete) {
            // Harvest produce
            ItemStack produce = farm.harvestProduce(batchesToHarvest);
            if (produce != null) {
                actor.getInventory().add(produce);

                // Also harvest seeds
                ItemStack seeds = farm.harvestSeeds(batchesToHarvest);
                if (seeds != null) {
                    actor.getInventory().add(seeds);
                }
            }

            harvestComplete = true;
        }
    }
}