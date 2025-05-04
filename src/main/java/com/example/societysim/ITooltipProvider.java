package com.example.societysim;

import com.example.societysim.engine.Camera;
import com.example.societysim.ui.Tooltip;

/**
 * Interface for any game object that can display a tooltip.
 * Enhanced with additional methods for tooltip customization.
 */
public interface ITooltipProvider {

    /**
     * Checks if the mouse cursor is over this object, considering camera transforms.
     *
     * @param mouseX Screen X position of mouse
     * @param mouseY Screen Y position of mouse
     * @param camera Camera for coordinate transforms
     * @return true if mouse is over this object
     */
    boolean isMouseOver(double mouseX, double mouseY, Camera camera);

    /**
     * Creates a tooltip for this object at the specified mouse position.
     * Only called if isMouseOver() returns true.
     *
     * @param mouseX Screen X position for tooltip
     * @param mouseY Screen Y position for tooltip
     * @return A tooltip instance with appropriate content
     */
    Tooltip createTooltip(double mouseX, double mouseY);

    /**
     * Gets the type of this object for tooltip categorization.
     * Default implementation returns "Object".
     *
     * @return A string representing the object type
     */
    default String getTooltipCategory() {
        return "Object";
    }
}