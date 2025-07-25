package com.example.societysim;

import com.example.societysim.ai.BehaviorRegistry;
import com.example.societysim.engine.*;
import com.example.societysim.engine.input.InputHandler;
import com.example.societysim.engine.input.MouseHandler;
import com.example.societysim.rendering.*;
import com.example.societysim.ui.UIManager;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.ui.components.Button;
import com.example.societysim.world.GameWorld;
import org.joml.Vector4f;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.*;

import java.nio.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.Callbacks.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * Main application class using LWJGL and OpenGL with enhanced mouse navigation.
 * Updated to use the unified rendering system with frustum culling.
 */
public class GameApp implements GameEngine {

    // Time control variables
    private boolean isPaused = false;
    private int speedMultiplier = 1; // 1 = normal speed, 2 = 2x, 3 = 4x, 4 = 8x
    private static final int[] SPEED_FACTORS = {1, 2, 4, 8}; // Mapping from speedMultiplier to actual speed factor
    private static final String[] SPEED_LABELS = {"1x", "2x", "4x", "8x"}; // Labels for speed buttons

    // UI buttons for time control
    private Button pauseButton;
    private Button playButton;
    private Button speedButton;

    // The window handle
    private long window;

    // Window dimensions
    public static int width = 800;
    public static int height = 600;

    // Game simulation components
    private SimulationEngine engine;
    private CalendarSystem calendar;
    private static final int TICKS_PER_SECOND = 20;
    private static final long SIM_STEP_NS = 1_000_000_000L / TICKS_PER_SECOND;
    private long lastSimTime = 0, lastFpsTime = 0, lastTpsTime = 0;
    private int frameCount = 0, tickCount = 0;
    private double currentFps = 0, currentTps = 0;

    // Unified renderer
    private WorldRenderer worldRenderer;

    // Camera and input
    private Camera camera;
    private InputHandler inputHandler;
    private MouseHandler mouseHandler;

    // Game world
    private GameWorld gameWorld;

    // UI manager
    private UIManager uiManager;

    // Debug overlay
    private DebugOverlay debugOverlay;

    // Debug flags
    private boolean showProgressBars = true;
    private boolean showPaths = true;
    private boolean enableFrustumCulling = true; // New flag for frustum culling

    public void run() {
        init();
        loop();

        // Free the window callbacks and destroy the window
        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);

        // Terminate GLFW and free the error callback
        glfwTerminate();
        glfwSetErrorCallback(null).free();
    }

    private void init() {
        // Setup an error callback
        GLFWErrorCallback.createPrint(System.err).set();

        // Initialize GLFW
        if (!glfwInit())
            throw new IllegalStateException("Unable to initialize GLFW");

        // Configure GLFW
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);

        // Create the window
        window = glfwCreateWindow(width, height, "Society Sim", NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create the GLFW window");

        // Setup key callback
        glfwSetKeyCallback(window, (window, key, scancode, action, mods) -> {
            // Toggle progress bars with 'P' key
            if (key == GLFW_KEY_P && action == GLFW_PRESS) {
                showProgressBars = !showProgressBars;
                System.out.println("Progress bars " + (showProgressBars ? "enabled" : "disabled"));

                // Update renderer settings
                worldRenderer.setShowProgressBars(showProgressBars);
            }

            // Toggle path rendering with 'T' key (T for Track/Trail)
            if (key == GLFW_KEY_T && action == GLFW_PRESS) {
                showPaths = !showPaths;
                System.out.println("Path rendering " + (showPaths ? "enabled" : "disabled"));

                // Update renderer settings
                worldRenderer.setShowPaths(showPaths);
            }

            // Toggle frustum culling with 'C' key
            if (key == GLFW_KEY_C && action == GLFW_PRESS) {
                enableFrustumCulling = !enableFrustumCulling;
                System.out.println("Frustum culling " + (enableFrustumCulling ? "enabled" : "disabled"));

                // Update renderer settings
                worldRenderer.setFrustumCulling(enableFrustumCulling);
            }

            // Spacebar toggles pause state
            if (key == GLFW_KEY_SPACE && action == GLFW_PRESS) {
                togglePause();
            }

            // Number keys control speed (1 for normal, 2 for 2x, 3 for 4x, 4 for 8x)
            if (action == GLFW_PRESS && key >= GLFW_KEY_1 && key <= GLFW_KEY_4) {
                setSpeedMultiplier(key - GLFW_KEY_0); // Convert key code to 1-4
                updateSpeedButton();
            }

            // Toggle debug info with F3 key
            if (key == GLFW_KEY_F3 && action == GLFW_PRESS) {
                boolean showingDebug = debugOverlay.toggleDebugInfo();
                System.out.println("Debug overlay " + (showingDebug ? "enabled" : "disabled"));
            }

            // Toggle detailed rendering stats with F4 key
            if (key == GLFW_KEY_F4 && action == GLFW_PRESS) {
                boolean showingDetails = debugOverlay.toggleRenderingDetails();
                System.out.println("Detailed rendering stats " + (showingDetails ? "enabled" : "disabled"));
            }

            // Toggle world stats with F5 key
            if (key == GLFW_KEY_F5 && action == GLFW_PRESS) {
                boolean showingWorldStats = debugOverlay.toggleWorldStats();
                System.out.println("World stats " + (showingWorldStats ? "enabled" : "disabled"));
            }

            // Toggle culling stats with F6 key
            if (key == GLFW_KEY_F6 && action == GLFW_PRESS) {
                boolean showingCullingStats = debugOverlay.toggleCullingStats();
                System.out.println("Culling stats " + (showingCullingStats ? "enabled" : "disabled"));
            }
            
            // Toggle trackpad zoom mode with F7 key (for debugging pinch gestures)
            if (key == GLFW_KEY_F7 && action == GLFW_PRESS) {
                boolean currentMode = mouseHandler.isForceTrackpadZoomMode();
                mouseHandler.setForceTrackpadZoomMode(!currentMode);
                System.out.println("Press F7 to toggle trackpad zoom mode (currently: " + 
                                 (mouseHandler.isForceTrackpadZoomMode() ? "FORCED" : "AUTO") + ")");
            }

            // Toggle wall placement mode with W key
            if (key == GLFW_KEY_W && action == GLFW_PRESS && (mods & GLFW_MOD_SHIFT) != 0) {
                mouseHandler.toggleWallPlacementMode();
            }

            // Show pathfinding statistics with F8 key
            if (key == GLFW_KEY_F8 && action == GLFW_PRESS) {
                if (gameWorld.getPathfindingService() != null) {
                    System.out.println(gameWorld.getPathfindingService().getGridStatistics());
                    gameWorld.getPathfindingService().forceGridUpdate();
                }
            }

            // Handle other key inputs
            inputHandler.handleKeyInput(window, key, scancode, action, mods);
        });

        // Setup resize callback
        glfwSetFramebufferSizeCallback(window, (window, width, height) -> {
            this.width = width;
            this.height = height;
            glViewport(0, 0, width, height);

            // Update camera and UI
            camera.updateViewport(width, height);
            uiManager.updateWindowSize(width, height);

            // Reposition time control buttons
            positionTimeControlButtons();
        });

        // Setup mouse callbacks
        glfwSetCursorPosCallback(window, (window, xpos, ypos) -> {
            mouseHandler.handleMouseMove(xpos, ypos);
        });

        glfwSetMouseButtonCallback(window, (window, button, action, mods) -> {
            mouseHandler.handleMouseButton(button, action, mods);
        });

        glfwSetScrollCallback(window, (window, xoffset, yoffset) -> {
            mouseHandler.handleScroll(xoffset, yoffset);
        });

        // Get the thread stack and push a new frame
        try (MemoryStack stack = stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);

            // Get the window size
            glfwGetWindowSize(window, pWidth, pHeight);

            // Get the resolution of the primary monitor
            GLFWVidMode vidmode = glfwGetVideoMode(glfwGetPrimaryMonitor());

            // Center the window
            glfwSetWindowPos(
                    window,
                    (vidmode.width() - pWidth.get(0)) / 2,
                    (vidmode.height() - pHeight.get(0)) / 2
            );
        } // the stack frame is popped automatically

        // Make the OpenGL context current
        glfwMakeContextCurrent(window);
        // Enable v-sync
        glfwSwapInterval(0);

        // Make the window visible
        glfwShowWindow(window);

        // Initialize OpenGL capabilities
        GL.createCapabilities();

        // Initialize game components
        initGame();
    }

    private void initGame() {
        // Initialize simulation engine
        engine = new SimulationEngine(Duration.ofSeconds(1));

        calendar = new CalendarSystem(1000, 1, 1, 6, 0);
        engine.registerSystem(calendar);

        // Set the calendar in BehaviorRegistry for time-dependent behaviors
        BehaviorRegistry.setCalendarSystem(calendar);

        // Create game world
        gameWorld = new GameWorld();
        gameWorld.setSimulationEngine(engine);
        gameWorld.setCalendar(calendar);

        // Create camera and input handlers with enhanced navigation capabilities
        camera = new Camera(width, height);

        // Initialize UI manager
        uiManager = new UIManager(width, height, camera, gameWorld);

        // Initialize debug overlay
        debugOverlay = new DebugOverlay(gameWorld);

        // Add additional UI elements
        addUIElements();

        // Initialize input handlers
        inputHandler = new InputHandler(camera, this);
        mouseHandler = new MouseHandler(camera, this, gameWorld);

        // Initialize unified renderer
        try {
            worldRenderer = new WorldRenderer(camera);
            worldRenderer.setShowPaths(showPaths);
            worldRenderer.setShowProgressBars(showProgressBars);
            worldRenderer.setFrustumCulling(enableFrustumCulling); // Set initial frustum culling state
        }
        catch (Exception e) {
            e.printStackTrace();
        }

        // Create initial world
        gameWorld.createInitialWorld();

        // Register systems
        engine.registerSystem(new PopulationSystem());
        engine.registerSystem(new ProductionSystem());
        engine.registerSystem(new TradeSystem());

        // Print debug information
        System.out.println("Game initialized with debugging visualizations");
        System.out.println("Press 'P' to toggle progress bars");
        System.out.println("Press 'T' to toggle path rendering");
        System.out.println("Press 'C' to toggle frustum culling");
        System.out.println("Press 'Space' to pause/play");
        System.out.println("Press '1', '2', '3', or '4' to set speed (1x, 2x, 4x, 8x)");
        System.out.println("Press 'F3' to toggle debug overlay");
        System.out.println("Press 'F4' to toggle detailed rendering stats");
        System.out.println("Press 'F5' to toggle world stats");
        System.out.println("Press 'F6' to toggle culling stats");
        System.out.println("Press 'F7' to toggle trackpad zoom mode (for testing pinch gestures)");
        System.out.println("Press 'Shift+W' to toggle wall placement mode");
        System.out.println("Press 'F8' to show pathfinding statistics and update grid");
    }

    /**
     * Adds additional UI elements to the UI manager.
     */
    private void addUIElements() {
        // Create and add time control buttons
        createTimeControlButtons();

        // Position buttons
        positionTimeControlButtons();

        // Add buttons to UI manager
        uiManager.addButton(pauseButton);
        uiManager.addButton(playButton);
        uiManager.addButton(speedButton);

        // Initially hide the play button (since game starts in play mode)
        playButton.setVisible(false);
    }

    /**
     * Creates the time control buttons.
     */
    private void createTimeControlButtons() {
        // Create pause button
        pauseButton = new Button(
                0, 0, 40, 40,
                "⏸️",
                this::togglePause
        );
        pauseButton.setTextSize(1.2f);
        pauseButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));

        // Create play button (initially hidden)
        playButton = new Button(
                0, 0, 40, 40,
                "▶️",
                this::togglePause
        );
        playButton.setTextSize(1.2f);
        playButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));

        // Create speed button with initial speed
        speedButton = new Button(
                0, 0, 40, 40,
                "1x",
                this::cycleSpeed
        );
        speedButton.setTextColor(new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
    }

    /**
     * Positions the time control buttons at the bottom of the screen.
     */
    private void positionTimeControlButtons() {
        // Position at the top center
        float buttonY = 10; // 10 pixels from the top
        float buttonSpacing = 10; // 10 pixels between buttons
        float centerX = width / 2.0f;

        pauseButton.setX(centerX - pauseButton.getWidth() - buttonSpacing / 2);
        pauseButton.setY(buttonY);

        playButton.setX(centerX - playButton.getWidth() - buttonSpacing / 2);
        playButton.setY(buttonY);

        speedButton.setX(centerX + buttonSpacing / 2);
        speedButton.setY(buttonY);
    }

    /**
     * Toggles the paused state.
     */
    public void togglePause() {
        isPaused = !isPaused;
        pauseButton.setVisible(!isPaused);
        playButton.setVisible(isPaused);

        // Print status to console
        System.out.println("Game " + (isPaused ? "paused" : "resumed"));
    }

    /**
     * Cycles through speed multipliers (1x -> 2x -> 4x -> 8x -> 1x)
     */
    public void cycleSpeed() {
        speedMultiplier = (speedMultiplier % 4) + 1;
        updateSpeedButton();

        // Print status to console
        System.out.println("Game speed set to " + SPEED_LABELS[speedMultiplier - 1]);
    }

    /**
     * Sets the speed multiplier directly (1-4).
     *
     * @param multiplier the speed multiplier index (1-4)
     */
    public void setSpeedMultiplier(int multiplier) {
        if (multiplier >= 1 && multiplier <= 4) {
            speedMultiplier = multiplier;
        }
    }

    /**
     * Updates the speed button text to match the current speed.
     */
    private void updateSpeedButton() {
        speedButton.setText(SPEED_LABELS[speedMultiplier - 1]);
    }

    private void loop() {
        // Set the clear color
        glClearColor(0.1f, 0.1f, 0.1f, 0.0f);

        // Enable alpha blending
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Initialize timing
        lastSimTime = System.nanoTime();
        lastFpsTime = lastSimTime;
        lastTpsTime = lastSimTime;

        // Main game loop
        while (!glfwWindowShouldClose(window)) {
            long now = System.nanoTime();

            // Update simulation at fixed time step, respecting pause and speed
            if (!isPaused) {
                int actualSpeedFactor = SPEED_FACTORS[speedMultiplier - 1];
                long timeToAdvance = SIM_STEP_NS / actualSpeedFactor;

                // Run multiple ticks based on speed multiplier
                while (now - lastSimTime >= timeToAdvance) {
                    engine.tick();
                    lastSimTime += timeToAdvance;
                    tickCount++;
                    gameWorld.removeDeadVillagers();
                }
            } else {
                // If paused, just update the last simulation time without ticking
                lastSimTime = now;
            }

            // Update input handlers
            inputHandler.update();

            // Update UI
            uiManager.update();

            // Update FPS and TPS counters
            updateFps(now);
            updateTps(now);

            // Render frame
            render();

            // Swap buffers and poll events
            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        // Clean up renderers
        worldRenderer.cleanup();
        RenderUtils.cleanup();
        uiManager.cleanup();
    }

    private void updateFps(long now) {
        frameCount++;
        if (now - lastFpsTime >= 1_000_000_000L) {
            currentFps = frameCount * 1_000_000_000.0 / (now - lastFpsTime);
            frameCount = 0;
            lastFpsTime = now;
        }
    }

    private void updateTps(long now) {
        if (now - lastTpsTime >= 1_000_000_000L) {
            currentTps = tickCount * 1_000_000_000.0 / (now - lastTpsTime);
            tickCount = 0;
            lastTpsTime = now;
        }
    }

    public void render() {
        // Clear the framebuffer
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        // Apply camera transformation
        camera.applyTransform();

        // Collection of all renderable objects
        List<IRenderable> renderables = new ArrayList<>();

        // Collect trees
        renderables.addAll(gameWorld.getTrees());

        // Collect stones
        renderables.addAll(gameWorld.getStones());

        // Collect walls
        renderables.addAll(gameWorld.getWalls());

        // Collect buildings
        renderables.addAll(gameWorld.getAllBuildings());

        // Collect villagers
        renderables.addAll(gameWorld.getVillagers());

        // Collect villages
        renderables.addAll(gameWorld.getVillages());

        // Set selected objects in the renderer
        worldRenderer.clearSelection();

        // Set selection based on UI Manager's selected object
        if (uiManager.getSelectedVillager() != null) {
            worldRenderer.selectObject(uiManager.getSelectedVillager());
        }

        if (uiManager.getSelectedBuilding() != null) {
            worldRenderer.selectObject(uiManager.getSelectedBuilding());
        }

        if (uiManager.getSelectedTree() != null) {
            worldRenderer.selectObject(uiManager.getSelectedTree());
        }

        if (uiManager.getSelectedStone() != null) {
            worldRenderer.selectObject(uiManager.getSelectedStone());
        }

        if (uiManager.getSelectedWall() != null) {
            worldRenderer.selectObject(uiManager.getSelectedWall());
        }

        if (uiManager.getSelectedVillage() != null) {
            worldRenderer.selectObject(uiManager.getSelectedVillage());
        }

        // Render all world objects with one call
        worldRenderer.render(renderables);

        // Update debug overlay with current rendering statistics
        debugOverlay.updateStatistics(renderables, worldRenderer.getDrawCallCount());

        // Update culling statistics
        debugOverlay.updateCullingStatistics(
                worldRenderer.getCulledObjectCount(),
                worldRenderer.getTotalObjectCount()
        );

        // Reset camera for UI rendering
        camera.resetTransform();

        // Render UI elements (tooltips, buttons, etc.)
        uiManager.render(calendar, currentFps, currentTps);

        // Render debug overlay
        debugOverlay.render(uiManager.getUIRenderer().getTextRenderer(), width, height, currentFps, currentTps);
    }

    // GameEngine interface implementation
    @Override
    public UIManager getUIManager() {
        return uiManager;
    }

    // Main program entry point
    public static void main(String[] args) {
        new GameApp().run();
    }
}