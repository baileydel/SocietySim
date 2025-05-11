package com.example.societysim.items;

/**
 * Represents an apple that can be harvested from trees.
 * Apples are edible and restore hunger.
 */
public class Apple extends EatableItem {
    private static final double NUTRITION_VALUE = 15.0;
    
    /**
     * Creates a new apple item.
     */
    public Apple() {
        super("apple", "Apple", NUTRITION_VALUE);
    }
}