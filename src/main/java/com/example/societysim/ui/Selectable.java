package com.example.societysim.ui;

/**
 * Interface for objects that can be selected in the UI.
 * Provides common methods for selection handling and information display.
 */
public interface Selectable {
    
    /**
     * Gets the name/title of this selectable object for display purposes.
     * @return the display name of the object
     */
    String getDisplayName();
    
    /**
     * Gets the type of this selectable object (e.g., "Villager", "Tree", "Building").
     * @return the type name of the object
     */
    String getSelectionType();
    
    /**
     * Gets the X position of this object in world coordinates.
     * @return the X position
     */
    float getX();
    
    /**
     * Gets the Y position of this object in world coordinates.
     * @return the Y position
     */
    float getY();
    
    /**
     * Gets additional information about this object for tooltip/info display.
     * @return additional information string, or null if none
     */
    default String getSelectionInfo() {
        return null;
    }
    
    /**
     * Called when this object is selected.
     * Allows the object to perform any selection-specific logic.
     */
    default void onSelected() {
        // Default implementation does nothing
    }
    
    /**
     * Called when this object is deselected.
     * Allows the object to perform any deselection-specific logic.
     */
    default void onDeselected() {
        // Default implementation does nothing
    }
}