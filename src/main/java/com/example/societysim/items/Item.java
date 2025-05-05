package com.example.societysim.items;

/**
 * Represents any in-game item (seeds, produce, etc.).
 */
public class Item {
    private final String id;           // unique identifier, e.g. "wheat", "wheat_seed"
    private final String displayName;  // human-readable name

    public Item(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
