package com.example.societysim.items;

/**
 * Represents a stack of a single Item, up to a maximum stack size.
 */
public class ItemStack {
    private final Item item;
    private int count;
    private final int maxStackSize;

    /**
     * Creates a stack with the default max size of 64.
     */
    public ItemStack(Item item, int count) {
        this(item, count, 64);
    }

    /**
     * Creates a stack with a custom max size.
     *
     * @param item the Item type
     * @param count initial count (will be clamped to [0, maxStackSize])
     * @param maxStackSize the maximum items allowed in this stack
     */
    public ItemStack(Item item, int count, int maxStackSize) {
        if (count < 0 || maxStackSize <= 0) {
            throw new IllegalArgumentException("Invalid count or maxStackSize");
        }
        this.item = item;
        this.maxStackSize = maxStackSize;
        this.count = Math.min(count, maxStackSize);
    }

    public Item getItem() {
        return item;
    }

    public int getCount() {
        return count;
    }

    public int getMaxStackSize() {
        return maxStackSize;
    }

    /** Returns true if this stack is empty (count == 0). */
    public boolean isEmpty() {
        return count == 0;
    }

    /** Returns true if this stack is at its max capacity. */
    public boolean isFull() {
        return count >= maxStackSize;
    }

    /**
     * Attempts to add up to amount items. 
     * @param amount the desired number to add
     * @return the number of items that could NOT be added (i.e. overflow)
     */
    public int add(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot add a negative amount");
        }
        int space = maxStackSize - count;
        int toAdd = Math.min(space, amount);
        count += toAdd;
        return amount - toAdd;
    }

    /**
     * Removes up to amount items from this stack.
     * @param amount the desired number to remove
     * @return the actual number removed
     */
    public int remove(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot remove a negative amount");
        }
        int removed = Math.min(count, amount);
        count -= removed;
        return removed;
    }

    /**
     * Splits off up to amount items into a new ItemStack.
     * @param amount the desired count for the new stack
     * @return a new ItemStack of the same item with `splitCount` items,
     *         or null if this stack was empty
     */
    public ItemStack split(int amount) {
        if (isEmpty()) return null;
        int splitCount = Math.min(amount, count);
        count -= splitCount;
        return new ItemStack(item, splitCount, maxStackSize);
    }

    /**
     * Can we merge another stack into this one?
     * They must be the same item, and there must be space.
     */
    public boolean canMerge(ItemStack other) {
        return other != null
            && other.item.getId().equals(item.getId())
            && !isFull();
    }

    /**
     * Merges as many items as possible from `other` into this stack.
     * @param other the stack to draw from
     * @return the number of items successfully merged
     */
    public int merge(ItemStack other) {
        if (!canMerge(other)) return 0;
        int toMerge = Math.min(other.count, maxStackSize - count);
        other.remove(toMerge);
        count += toMerge;
        return toMerge;
    }

    @Override
    public String toString() {
        return String.format("%s x%d", item.getDisplayName(), count);
    }
}
