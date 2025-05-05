package com.example.societysim.entity;

import com.example.societysim.items.Item;
import com.example.societysim.items.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Inventory {
    private final List<ItemStack> stacks = new ArrayList<>();

    /** Add an ItemStack to this inventory, merging if possible. */
    public void add(ItemStack toAdd) {
        int remaining = toAdd.getCount();
        for (ItemStack stack : stacks) {
            if (stack.canMerge(toAdd)) {
                remaining = stack.add(remaining);
                if (remaining == 0) return;
            }
        }
        // still some left → new stack
        stacks.add(new ItemStack(toAdd.getItem(), remaining, toAdd.getMaxStackSize()));
    }

    /**
     * Add a number of items of the given type to this inventory.
     * @param item the Item type to add
     * @param count the number of items to add
     */
    public void add(Item item, int count) {
        if (count <= 0) return;
        add(new ItemStack(item, count));
    }

    /**
     * Remove up to `count` of `item` from inventory.
     * @return how many were actually removed.
     */
    public int remove(Item item, int count) {
        int needed = count;
        Iterator<ItemStack> it = stacks.iterator();
        while (it.hasNext() && needed > 0) {
            ItemStack stack = it.next();
            if (stack.getItem().getId().equals(item.getId())) {
                int removed = stack.remove(needed);
                needed -= removed;
                if (stack.isEmpty()) it.remove();
            }
        }
        return count - needed;
    }

    /** How many of this item do I have total? */
    public int getCount(Item item) {
        return stacks.stream()
                     .filter(s -> s.getItem().getId().equals(item.getId()))
                     .mapToInt(ItemStack::getCount)
                     .sum();
    }

    /** Expose all stacks for UI. */
    public List<ItemStack> getStacks() {
        return stacks;
    }
}
