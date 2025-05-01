package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.Item;
import com.example.societysim.ItemStack;
import com.example.societysim.entity.Villager;
import java.util.List;

public class CookingTask extends ProducingTask {
    private static final int    DURATION       = 200;
    private static final int    WHEAT_REQUIRED = 3;

    public CookingTask(Villager actor, Building site) {
        super(
                "Cooking Bread",
                DURATION,
                actor,
                site,
                List.of(
                        new ItemStack(new Item("wheat", "Wheat"), WHEAT_REQUIRED)
                )
        );
    }

    @Override
    protected ItemStack getOutput() {
        return new ItemStack(new Item("bread", "Bread"), 1);
    }
}
