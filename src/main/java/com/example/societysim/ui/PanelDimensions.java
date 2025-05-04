package com.example.societysim.ui;

/**
 * Simple class to store panel dimensions.
 * Used for calculating panel sizes even when not rendering them.
 */
public class PanelDimensions {
    float width  = 0;
    float height = 0;
    
    public PanelDimensions() {}
    
    public PanelDimensions(float w, float h) { 
        width = w; 
        height = h; 
    }
}