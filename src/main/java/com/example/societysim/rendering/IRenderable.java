package com.example.societysim.rendering;

import org.joml.Vector4f;

/**
 * Interface for any object that can be rendered in the game world.
 * This is the core of the component-based rendering system.
 */
public interface IRenderable {
    /**
     * Gets vertices for rendering this object.
     * Each implementation should return vertices appropriate for its rendering needs.
     * 
     * @return array of vertices in the format [x1,y1,z1, x2,y2,z2, ...]
     */
    float[] getVertices();
    
    /**
     * Gets the indices for rendering this object.
     * Indices define how vertices are connected to form triangles.
     * 
     * @return array of indices
     */
    int[] getIndices();
    
    /**
     * Gets the color for this object.
     * 
     * @param isSelected whether the object is currently selected
     * @return the color as RGBA
     */
    Vector4f getColor(boolean isSelected);
    
    /**
     * Gets the position of this object.
     * 
     * @return array containing [x, y, z] position
     */
    float[] getPosition();
    
    /**
     * Gets the size (dimensions) of this object.
     * 
     * @return array containing [width, height, depth]
     */
    float[] getSize();
    
    /**
     * Gets the type of this renderable.
     * Used for batching similar objects together.
     * 
     * @return the object type
     */
    RenderableType getType();
    
    /**
     * Optional method for custom rendering logic.
     * Override this for objects with special rendering needs.
     * 
     * @param renderer the world renderer
     * @param isSelected whether the object is currently selected
     */
    default void customRender(WorldRenderer renderer, boolean isSelected) {
        // Default implementation does nothing
    }
    
    /**
     * Enum defining different types of renderable objects for batching purposes.
     */
    enum RenderableType {
        ENTITY,
        BUILDING,
        TREE,
        STONE,
        UI_ELEMENT,
        EFFECT
    }
}