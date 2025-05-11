// src/main/java/com/example/societysim/items/Items.java
package com.example.societysim.items;

/**
 * Central list of every in‐game Item.
 * Use ITEMS.BREAD, ITEMS.APPLE, etc.
 */
public final class Items {
    private Items() {}

    public static final Item BREAD = new EatableItem("bread", "Bread", 25.0);
    public static final Item APPLE = new EatableItem("apple", "Apple", 15.0);

    static {

        ItemRegistry.register(BREAD);
        ItemRegistry.register(APPLE);

    }
}
