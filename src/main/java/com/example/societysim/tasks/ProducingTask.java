package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.ItemStack;
import com.example.societysim.entity.Villager;
import java.util.List;

/**
 * A Task which, once started, immediately consumes its input items,
 * then after its duration yields one output ItemStack into the actor’s inventory.
 */
public abstract class ProducingTask extends LocationalTask {
    protected final Villager actor;
    private boolean produced = false;

    /**
     * @param name        human-readable name (e.g. “Cooking Bread”)
     * @param duration    ticks required to complete
     * @param actor       the villager who will receive the output
     * @param requiredAt  building where the task must be performed (non-null)
     * @param inputs      list of items & counts to consume at the start
     * @throws IllegalStateException if the actor lacks any of the required inputs
     */
    public ProducingTask(
            String name,
            int duration,
            Villager actor,
            Building requiredAt,
            List<ItemStack> inputs
    ) {
        super(name, duration, requiredAt);
        this.actor = actor;

        // consume each input immediately
        for (ItemStack cost : inputs) {
            int removed = actor.getInventory().remove(
                    cost.getItem(), cost.getCount()
            );
            if (removed < cost.getCount()) {
                throw new IllegalStateException(
                        "Not enough “" + cost.getItem().getDisplayName() +
                                "” to start “" + name +
                                "” (need " + cost.getCount() +
                                ", had " + removed + ")"
                );
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        // once duration reached, add the output exactly once
        if (isComplete() && !produced) {
            actor.getInventory().add(getOutput());
            produced = true;
        }
    }

    /**
     * @return the single ItemStack to add when this task finishes
     */
    protected abstract ItemStack getOutput();
}
