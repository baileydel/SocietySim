// src/main/java/com/example/societysim/items/ItemRegistry.java
package com.example.societysim.items;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class ItemRegistry {
    // map id → one canonical Item instance
    private static final Map<String, Item> ITEMS = new HashMap<>();

    /** Called by Items static block to register each constant. */
    public static void register(Item item) {
        ITEMS.put(item.getId(), item);
    }

    /** Fetch the canonical Item by its id (or null if unknown). */
    public static Item get(String id) {
        return ITEMS.get(id);
    }

    /** Unmodifiable view if you need to inspect all registered items. */
    public static Map<String, Item> all() {
        return Collections.unmodifiableMap(ITEMS);
    }
}
