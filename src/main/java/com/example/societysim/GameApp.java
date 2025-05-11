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
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.*;

import java.nio.*;
import java.time.Duration;

import static org.lwjgl.glfw.Callbacks.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * Main application class using LWJGL and OpenGL with enhanced mouse navigation.
 * Updated to support infinite world size.
 */
public class GameApp implements GameEngine {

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

    // OpenGL Renderers
    private EntityRenderer entityRenderer;
    private BuildingRenderer buildingRenderer;

    // Camera and input
    private Camera camera;
    private InputHandler inputHandler;
    private MouseHandler mouseHandler;

    // Game world
    private GameWorld gameWorld;

    // UI manager
    private UIManager uiManager;

    // Debug flags
    private boolean showProgressBars = true;
    private boolean showPaths = true;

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
        window = glfwCreateWindow(width, height, "Medieval Economy Simulation", NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create the GLFW window");

        // Setup key callback
        glfwSetKeyCallback(window, (window, key, scancode, action, mods) -> {
            // Toggle progress bars with 'P' key
            if (key == GLFW_KEY_P && action == GLFW_PRESS) {
                showProgressBars = !showProgressBars;
                System.out.println("Progress bars " + (showProgressBars ? "enabled" : "disabled"));

                // Update renderer settings
                if (entityRenderer != null) {
                    entityRenderer.setShowProgressBars(showProgressBars);
                }
            }

            // Toggle path rendering with 'T' key (T for Track/Trail)
            if (key == GLFW_KEY_T && action == GLFW_PRESS) {
                showPaths = !showPaths;
                System.out.println("Path rendering " + (showPaths ? "enabled" : "disabled"));

                // Update renderer settings
                if (entityRenderer != null) {
                    entityRenderer.setShowPaths(showPaths);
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

        // No need to set camera constraints for infinite world
        // camera.clearDragConstraints();

        // Initialize UI manager
        uiManager = new UIManager(width, height, camera, gameWorld);

        // Add additional UI elements
        addUIElements();

        // Initialize input handlers
        inputHandler = new InputHandler(camera, this);
        mouseHandler = new MouseHandler(camera, this, gameWorld);

        // Initialize renderers
        try {
            entityRenderer = new EntityRenderer(camera);
            entityRenderer.setShowPaths(showPaths);
            entityRenderer.setShowProgressBars(showProgressBars);
        }
        catch (Exception e) {
            e.printStackTrace();
        }

        buildingRenderer = new BuildingRenderer(camera);

        // Initialize utility renderers
        try {
            RenderUtils.initRectangleRendering();
            RenderUtils.initLineRendering();
        } catch (Exception e) {
            System.err.println("Failed to initialize utility renderers: " + e.getMessage());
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
        System.out.println("Press 'F' to force farm tasks for all farmers");
    }

    /**
     * Adds additional UI elements to the UI manager.
     */
    private void addUIElements() {
        // Add a button that prints a statement when clicked
        Button printButton = new Button(
                10, 120, 150, 40,
                "Print Statement",
                () -> System.out.println("Button clicked! This is a test print statement.")
        );
        uiManager.addButton(printButton);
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

            // Update simulation at fixed time step
            if (now - lastSimTime >= SIM_STEP_NS) {
                engine.tick();
                lastSimTime += SIM_STEP_NS;
                tickCount++;
                gameWorld.removeDeadVillagers();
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
        entityRenderer.cleanup();
        buildingRenderer.cleanup();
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

        // Render buildings
        buildingRenderer.render(gameWorld.getAllBuildings(), uiManager.getSelectedBuilding());

        // Render village borders
        buildingRenderer.renderVillageBorders(gameWorld.getVillages(), uiManager.getSelectedVillage());

        // Render entities
        entityRenderer.render(gameWorld.getVillagers(), uiManager.getSelectedVillager());

        // Reset camera for UI rendering
        camera.resetTransform();

        // Render UI elements (tooltips, buttons, etc.)
        uiManager.render(calendar, currentFps, currentTps);
    }

    // GameEngine interface implementation
    @Override
    public UIManager getUIManager() {
        return uiManager;
    }

    /**
     * Gets whether progress bars should be displayed.
     *
     * @return true if progress bars should be shown
     */
    public boolean shouldShowProgressBars() {
        return showProgressBars;
    }

    /**
     * Gets whether path rendering should be displayed.
     *
     * @return true if paths should be shown
     */
    public boolean shouldShowPaths() {
        return showPaths;
    }

    // Main program entry point
    public static void main(String[] args) {
        new GameApp().run();
    }
}