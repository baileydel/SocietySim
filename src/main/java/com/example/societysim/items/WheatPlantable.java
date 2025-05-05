package com.example.societysim.items;

/**
 * 1 seed → 2 wheat + 2 seeds after growing.
 */
public class WheatPlantable implements IPlantable {
    private static final int GROW_DURATION         = 1200;
    private static final int SEEDS_PER_BATCH       = 1;
    private static final int PRODUCE_PER_BATCH     = 2;
    private static final int SEED_RETURN_PER_BATCH = 2;

    @Override public int getGrowDuration()              { return GROW_DURATION; }
    @Override public Item getSeedItem()                 { return new Item("wheat_seed", "Wheat Seed"); }
    @Override public int getSeedsPerBatch()             { return SEEDS_PER_BATCH; }
    @Override public Item getProduceItem()              { return new Item("wheat", "Wheat"); }
    @Override public int getProducePerBatch()           { return PRODUCE_PER_BATCH; }
    @Override public int getSeedReturnPerBatch()        { return SEED_RETURN_PER_BATCH; }
}
