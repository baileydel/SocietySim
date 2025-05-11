package com.example.societysim.items;

/**
 * Marker for items that can be eaten.
 * Defines how much hunger they restore.
 */
public interface IEatable {
    /** How much “hunger points” this item restores when eaten. */
    double getNutritionValue();

}
