package com.example.societysim.entity;

import com.example.societysim.items.EatableItem;
import com.example.societysim.items.Item;
import com.example.societysim.items.ItemRegistry;
import com.example.societysim.items.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Inventory implements IContainer {
    private final List<ItemStack> stacks = new ArrayList<>();

    /**
     * Add an ItemStack to this inventory, merging if possible.
     */
    @Override
    public void add(ItemStack toAdd) {
        int remaining = toAdd.getCount();
        for (ItemStack stack : stacks) {
            if (stack.canMerge(toAdd)) {
                remaining = stack.add(remaining);
                if (remaining == 0) return;
            }
        }
        // still some left → new stack
        stacks.add(new ItemStack(
                toAdd.getItem(),
                remaining,
                toAdd.getMaxStackSize()
        ));
    }

    /**
     * Add a number of items of the given type to this inventory.
     */
    @Override
    public void add(Item item, int count) {
        if (count <= 0) return;
        add(new ItemStack(item, count));
    }

    /**
     * Add a number of items by ID, using the ItemRegistry internally.
     */
    @Override
    public void add(String itemId, int count) {
        if (count <= 0) return;
        Item item = ItemRegistry.get(itemId);
        if (item == null) {
            throw new IllegalArgumentException("Unknown item ID: " + itemId);
        }
        add(item, count);
    }

    /**
     * Remove up to `count` of the given item from inventory.
     * @return how many were actually removed.
     */
    @Override
    public int remove(Item item, int count) {
        int needed = count;
        Iterator<ItemStack> it = stacks.iterator();
        while (it.hasNext() && needed > 0) {
            ItemStack stack = it.next();
            if (stack.getItem().getId().equals(item.getId())) {
                int removed = stack.remove(needed);
                needed -= removed;
                if (stack.isEmpty()) {
                    it.remove();
                }
            }
        }
        return count - needed;
    }

    /**
     * Remove up to `count` of the given edible item from inventory.
     */
    @Override
    public int remove(EatableItem edible, int count) {
        return remove((Item) edible, count);
    }

    /**
     * Consume up to `count` of the given item (alias for remove).
     */
    @Override
    public int consume(Item item, int count) {
        return remove(item, count);
    }

    /**
     * Consume up to `count` of the given edible item.
     */
    @Override
    public int consume(EatableItem edible, int count) {
        return remove((Item) edible, count);
    }

    /**
     * Consume a single unit of the given item.
     * @return true if one was consumed.
     */
    @Override
    public boolean consumeOne(Item item) {
        return remove(item, 1) > 0;
    }

    /**
     * Consume a single unit of the given edible item.
     * @return true if one was consumed.
     */
    @Override
    public boolean consumeOne(EatableItem edible) {
        return remove((Item) edible, 1) > 0;
    }

    /**
     * How many of this item do I have total?
     */
    @Override
    public int getCount(Item item) {
        return stacks.stream()
                .filter(s -> s.getItem().getId().equals(item.getId()))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    /**
     * How many of this edible item do I have total?
     */
    @Override
    public int getCount(EatableItem edible) {
        return getCount((Item) edible);
    }

    /**
     * Expose all stacks for UI.
     */
    @Override
    public List<ItemStack> getStacks() {
        return stacks;
    }
}
