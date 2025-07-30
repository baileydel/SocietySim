package com.example.societysim;

import com.example.societysim.ai.BehaviorRegistry;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.engine.Camera;
import com.example.societysim.engine.GameEngine;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.engine.ThreadSafeStats;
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
    private static final int BASE_TICKS_PER_SECOND = 20;
    private long lastSimTime = 0, lastTpsTime = 0;
    private int tickCount = 0;
    private double currentTps = 0;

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

    // Stats tracking
    private ThreadSafeStats sharedStats;

    // Debug flags
    private boolean showProgressBars = true;
    private boolean showPaths = true;
    private boolean enableFrustumCulling = true;

    public void run() {
        init();
        loop();

        // No render thread cleanup needed for single-threaded rendering

        // Cleanup window
        window.destroy();
    }

    private void init() {
        // Initialize thread-safe stats sharing
        sharedStats = new ThreadSafeStats();
        
        // Initialize basic game components (non-OpenGL)
        initGameComponents();

        // Create and initialize window with components (uiManager will be null initially)
        window = new Window("Society Sim", camera, null, inputHandler, mouseHandler);

        // Initialize OpenGL context on main thread (single-threaded rendering)
        window.makeContextCurrent();
        
        // Set the clear color and enable blending
        glClearColor(0.1f, 0.1f, 0.1f, 0.0f);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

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
            // Initialize UI manager with time controls (will initialize OpenGL components on render thread)
            uiManager = new UIManager(Window.DEFAULT_WIDTH, Window.DEFAULT_HEIGHT, camera, engine);
            
            // Set the UI manager in the window for resize callbacks
            window.setUIManager(uiManager);
            
            // Set the UI manager in the mouse handler for tooltips
            mouseHandler.setUIManager(uiManager);
            
            // Set the mouse handler in the UI manager for tooltip updates
            uiManager.setMouseHandler(mouseHandler);

            // Initialize debug overlay
            debugOverlay = new DebugOverlay(gameWorld);
            
            // Initialize unified renderer (OpenGL initialization on main thread)
            worldRenderer = new WorldRenderer(camera);
            worldRenderer.setShowPaths(showPaths);
            worldRenderer.setShowProgressBars(showProgressBars);
            worldRenderer.setFrustumCulling(enableFrustumCulling);
            
            // Set the world renderer in UI manager for inventory rendering
            uiManager.setWorldRenderer(worldRenderer);
            
            // Initialize render manager (OpenGL setup on main thread)
            renderManager = new RenderManager(camera, worldRenderer, uiManager, debugOverlay);
            renderManager.setupWithGameWorld(gameWorld);
            
            // Initialize OpenGL components directly on main thread
            renderManager.initializeOpenGLComponents();
            
            // Load villager texture after OpenGL context is ready
            com.example.societysim.entity.Villager.loadVillagerTexture();
            
            System.out.println("Rendering system components initialized (single-threaded)");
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
        // Initialize timing
        lastSimTime = System.nanoTime();
        lastTpsTime = lastSimTime;

        // Frame timing
        long lastFrameTime = 0;
        int frameCount = 0;
        double currentFps = 0;
        long lastFpsTime = System.nanoTime();

        // Main loop (simulation and rendering on main thread)
        while (!window.shouldClose()) {
            long now = System.nanoTime();

            // Update simulation at dynamic time step based on speed, respecting pause
            if (!engine.isPaused()) {
                int speedFactor = engine.getSpeedFactor();
                long dynamicSimStepNs = 1_000_000_000L / (BASE_TICKS_PER_SECOND * speedFactor);

                // Tick at the adjusted rate
                if (now - lastSimTime >= dynamicSimStepNs) {
                    engine.tick();
                    lastSimTime += dynamicSimStepNs;
                    tickCount++;
                    gameWorld.removeDeadVillagers();
                }
            } else {
                // If paused, just update the last simulation time without ticking
                lastSimTime = now;
            }

            // Update input handlers
            inputHandler.update();

            // Update UI (non-rendering updates)
            uiManager.update();

            // Update TPS counter
            updateTps(now);

            // Render frame
            renderManager.render(calendar, window.getWidth(), window.getHeight(), currentFps, currentTps);
            window.swapBuffers();

            // Update FPS counter
            frameCount++;
            if (now - lastFpsTime >= 1_000_000_000L) {
                currentFps = frameCount * 1_000_000_000.0 / (now - lastFpsTime);
                sharedStats.updateFps(currentFps);
                frameCount = 0;
                lastFpsTime = now;
            }

            // Poll events (required on main thread for GLFW)
            window.pollEvents();
            
            // Sleep briefly to avoid busy waiting
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        // Clean up renderers
        renderManager.cleanup();
        RenderUtils.cleanup();
        uiManager.cleanup();
    }

    private void updateTps(long now) {
        if (now - lastTpsTime >= 1_000_000_000L) {
            currentTps = tickCount * 1_000_000_000.0 / (now - lastTpsTime);
            sharedStats.updateTps(currentTps); // Share TPS with render thread
            tickCount = 0;
            lastTpsTime = now;
        }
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