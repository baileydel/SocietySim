package com.example.societysim;

import com.example.societysim.ai.BehaviorRegistry;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.GameEngine;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.engine.Window;
import com.example.societysim.engine.input.InputHandler;
import com.example.societysim.engine.input.MouseHandler;
import com.example.societysim.rendering.DebugOverlay;
import com.example.societysim.rendering.RenderManager;
import com.example.societysim.rendering.RenderUtils;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.UIManager;
import com.example.societysim.world.GameWorld;
import java.time.Duration;

import static org.lwjgl.opengl.GL11.*;

/**
 * Main application class using LWJGL and OpenGL with enhanced mouse navigation.
 * Updated to use the unified rendering system with frustum culling.
 */
public class GameApp implements GameEngine {

    // Time control is now handled by SimulationEngine

    // The window
    private Window window;

    // Game simulation components
    private SimulationEngine engine;
    private CalendarSystem calendar;
    private static final int TICKS_PER_SECOND = 20;
    private static final long SIM_STEP_NS = 1_000_000_000L / TICKS_PER_SECOND;
    private long lastSimTime = 0, lastFpsTime = 0, lastTpsTime = 0;
    private int frameCount = 0, tickCount = 0;
    private double currentFps = 0, currentTps = 0;

    // Rendering system
    private WorldRenderer worldRenderer;
    private RenderManager renderManager;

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
    private boolean enableFrustumCulling = true;

    public void run() {
        init();
        loop();

        // Cleanup window
        window.destroy();
    }

    private void init() {
        // Initialize basic game components (non-OpenGL)
        initGameComponents();

        // Create and initialize window with components (uiManager will be null initially)
        window = new Window("Society Sim", camera, null, inputHandler, mouseHandler);
        window.initialize();
        
        // Initialize rendering system after OpenGL context is ready
        initRenderingSystem();
    }

    private void initGameComponents() {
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

        // Create camera (no OpenGL calls)
        camera = new Camera(Window.DEFAULT_WIDTH, Window.DEFAULT_HEIGHT);

        // Initialize input handlers (no OpenGL calls)
        inputHandler = new InputHandler(camera, this);
        mouseHandler = new MouseHandler(camera, this, gameWorld);

        // Create initial world
        gameWorld.createInitialWorld();
    }
    
    private void initRenderingSystem() {
        try {
            // Initialize UI manager with time controls (requires OpenGL context for UIRenderer)
            uiManager = new UIManager(Window.DEFAULT_WIDTH, Window.DEFAULT_HEIGHT, camera, engine);
            
            // Set the UI manager in the window for resize callbacks
            window.setUIManager(uiManager);
            
            // Set the UI manager in the mouse handler for tooltips
            mouseHandler.setUIManager(uiManager);

            // Initialize debug overlay
            debugOverlay = new DebugOverlay(gameWorld);
            
            // Initialize unified renderer (requires OpenGL context)
            worldRenderer = new WorldRenderer(camera);
            worldRenderer.setShowPaths(showPaths);
            worldRenderer.setShowProgressBars(showProgressBars);
            worldRenderer.setFrustumCulling(enableFrustumCulling);
            
            // Set the world renderer in UI manager for inventory rendering
            uiManager.setWorldRenderer(worldRenderer);
            
            // Initialize render manager
            renderManager = new RenderManager(camera, worldRenderer, uiManager, debugOverlay);
            renderManager.setupWithGameWorld(gameWorld);
            
            // Preload textures to avoid loading during rendering
            com.example.societysim.entity.Villager.loadVillagerTexture();
        }
        catch (Exception e) {
            System.err.println("Error during rendering system initialization:");
            e.printStackTrace();
        }
        
        // Set game components in input handler (now that renderManager exists)
        inputHandler.setGameComponents(engine, uiManager, debugOverlay, renderManager, gameWorld, mouseHandler);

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
        System.out.println("Press 'F9' to toggle coordinate debugging display");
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
        while (!window.shouldClose()) {
            long now = System.nanoTime();

            // Update simulation at fixed time step, respecting pause and speed
            if (!engine.isPaused()) {
                int actualSpeedFactor = engine.getSpeedFactor();

                // Run multiple ticks based on speed multiplier
                for (int i = 0; i < actualSpeedFactor && now - lastSimTime >= SIM_STEP_NS; i++) {
                    engine.tick();
                    lastSimTime += SIM_STEP_NS;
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
            window.swapBuffers();
            window.pollEvents();
        }

        // Clean up renderers
        renderManager.cleanup();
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
        renderManager.render(calendar, window.getWidth(), window.getHeight(), currentFps, currentTps);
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