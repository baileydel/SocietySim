package com.example.societysim.engine;

import com.example.societysim.ui.UIManager;

/**
 * Interface for the game engine that handles game state and actions.
 * Updated to use UIManager for selection and UI-related actions.
 */
public interface GameEngine {

    /**
     * Gets the UI manager used by the engine.
     *
     * @return the UI manager instance
     */
    UIManager getUIManager();
}