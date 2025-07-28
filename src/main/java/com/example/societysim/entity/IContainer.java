package com.example.societysim.entity;

import com.example.societysim.items.EatableItem;
import com.example.societysim.items.Item;
import com.example.societysim.items.ItemStack;

import java.util.List;

/**
 * Interface for containers that can hold items.
 * This includes inventories, storage containers, and other item-holding entities.
 */
public interface IContainer {
    
    /**
     * Add an ItemStack to this container, merging if possible.
     * 
     * @param toAdd the ItemStack to add
     */
    void add(ItemStack toAdd);
    
    /**
     * Add a number of items of the given type to this container.
     * 
     * @param item the item type to add
     * @param count the number of items to add
     */
    void add(Item item, int count);
    
    /**
     * Add a number of items by ID, using the ItemRegistry internally.
     * 
     * @param itemId the ID of the item to add
     * @param count the number of items to add
     */
    void add(String itemId, int count);
    
    /**
     * Remove up to `count` of the given item from container.
     * 
     * @param item the item type to remove
     * @param count the maximum number to remove
     * @return how many were actually removed
     */
    int remove(Item item, int count);
    
    /**
     * Remove up to `count` of the given edible item from container.
     * 
     * @param edible the edible item to remove
     * @param count the maximum number to remove
     * @return how many were actually removed
     */
    int remove(EatableItem edible, int count);
    
    /**
     * Consume up to `count` of the given item (alias for remove).
     * 
     * @param item the item type to consume
     * @param count the maximum number to consume
     * @return how many were actually consumed
     */
    int consume(Item item, int count);
    
    /**
     * Consume up to `count` of the given edible item.
     * 
     * @param edible the edible item to consume
     * @param count the maximum number to consume
     * @return how many were actually consumed
     */
    int consume(EatableItem edible, int count);
    
    /**
     * Consume a single unit of the given item.
     * 
     * @param item the item to consume
     * @return true if one was consumed
     */
    boolean consumeOne(Item item);
    
    /**
     * Consume a single unit of the given edible item.
     * 
     * @param edible the edible item to consume
     * @return true if one was consumed
     */
    boolean consumeOne(EatableItem edible);
    
    /**
     * How many of this item do I have total?
     * 
     * @param item the item to count
     * @return the total count of this item
     */
    int getCount(Item item);
    
    /**
     * How many of this edible item do I have total?
     * 
     * @param edible the edible item to count
     * @return the total count of this edible item
     */
    int getCount(EatableItem edible);
    
    /**
     * Expose all stacks for UI and other uses.
     * 
     * @return a list of all ItemStacks in this container
     */
    List<ItemStack> getStacks();
}