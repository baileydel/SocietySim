package com.example.societysim.items;

/**
 * A superclass for all edible Items,
 * so you don’t repeat the nutrition‐field logic.
 */
public class EatableItem extends Item implements IEatable {
    private final double nutritionValue;

    protected EatableItem(String id, String displayName, double nutritionValue) {
        super(id, displayName);
        this.nutritionValue = nutritionValue;
    }

    @Override
    public double getNutritionValue() {
        return nutritionValue;
    }
}
