package com.example.societysim.items;

public interface IPlantable {
    /** How many ticks it takes this crop to mature. */
    int getGrowDuration();

    /** Which seed item is consumed when planting. */
    Item getSeedItem();

    /** How many seeds are consumed per planting batch. */
    int getSeedsPerBatch();

    /** Which produce item is yielded when harvested. */
    Item getProduceItem();

    /** How many produce items you get per batch. */
    int getProducePerBatch();

    /** How many seeds are returned to inventory per batch. */
    int getSeedReturnPerBatch();
}
