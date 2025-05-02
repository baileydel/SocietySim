package com.example.societysim;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.*;
import com.example.societysim.entity.Villager;
import com.example.societysim.rendering.*;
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
 */
public class GameApp implements GameEngine {

    // The window handle
    private long window;

    // Window dimensions
    private int width = 800;
    private int height = 600;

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
    private UIRenderer uiRenderer;

    // Camera and input
    private Camera camera;
    private InputHandler inputHandler;
    private MouseHandler mouseHandler;

    // Game world
    private GameWorld gameWorld;

    // Selection
    private Village selectedVillage = null;
    private Villager selectedVillager = null;
    private Building selectedBuilding = null;

    // UI feedback for navigation
    private boolean showNavigationHelp = true;
    private long navigationHelpTimer = 0;
    private static final long NAVIGATION_HELP_DURATION = 5000; // 5 seconds

    // Farm task modes
    public enum FarmTaskMode {
        AUTO,       // Automatically choose plant or harvest
        PLANT_ONLY, // Only plant seeds
        HARVEST_ONLY // Only harvest produce
    }

    private static FarmTaskMode currentFarmTaskMode = FarmTaskMode.AUTO;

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
            if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE)
                glfwSetWindowShouldClose(window, true);

            // Handle other key inputs
            inputHandler.handleKeyInput(window, key, scancode, action, mods);

            // Navigation help toggle
            if (key == GLFW_KEY_H && action == GLFW_PRESS) {
                showNavigationHelp = !showNavigationHelp;
                if (showNavigationHelp) {
                    navigationHelpTimer = System.currentTimeMillis();
                }
            }
        });

        // Setup resize callback
        glfwSetFramebufferSizeCallback(window, (window, width, height) -> {
            this.width = width;
            this.height = height;
            glViewport(0, 0, width, height);

            // Update camera and renderers
            camera.updateViewport(width, height);
            if (uiRenderer != null) {
                uiRenderer.updateWindowSize(width, height);
            }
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
        glfwSwapInterval(1);

        // Make the window visible
        glfwShowWindow(window);

        // Initialize OpenGL capabilities
        GL.createCapabilities();

        // Initialize game components
        initGame();

        // Initialize navigation help timer
        navigationHelpTimer = System.currentTimeMillis();
    }

    private void initGame() {
        // Initialize simulation engine
        engine = new SimulationEngine(Duration.ofSeconds(1));

        // Initialize calendar
        calendar = new CalendarSystem(1000, 1, 1, 6, 0);
        engine.registerSystem(calendar);

        // Create game world
        gameWorld = new GameWorld();

        // Create camera and input handlers with enhanced navigation capabilities
        camera = new Camera(width, height);

        // Set camera constraints to prevent going too far outside the game area
        float worldSize = 1000f; // Adjust based on game world size
        camera.setDragConstraints(-worldSize, -worldSize, worldSize, worldSize);

        // Initialize input handlers
        inputHandler = new InputHandler(camera, this);
        mouseHandler = new MouseHandler(camera, this, gameWorld);

        // Initialize renderers
        entityRenderer = new EntityRenderer(camera);
        buildingRenderer = new BuildingRenderer(camera);
        uiRenderer = new UIRenderer(width, height);

        // Create initial village and entities
        createInitialWorld();

        // Register systems
        engine.registerSystem(new PopulationSystem());
        engine.registerSystem(new ProductionSystem());
        engine.registerSystem(new TradeSystem());
    }

    private void createInitialWorld() {
        // Create a village
        Village village = new Village("Village A", 300, 80, 200, 100);
        gameWorld.addVillage(village);
        engine.registerSystem(village);

        // Add buildings
        Building house = new Building("House", village.getX() + 20, village.getY() + 40, 30, 30);
        village.addBuilding(house);
        engine.registerSystem(house);

        Farm farm = new Farm(village.getX() + 60, village.getY() + 40, 40, 40, new WheatPlantable());
        village.addBuilding(farm);
        engine.registerSystem(farm);

        // Add villager
        Villager farmer = new Villager(village, 8);
        farmer.setRole("Farmer");
        farmer.getInventory().add(new ItemStack(new WheatPlantable().getSeedItem(), 5));
        gameWorld.addVillager(farmer);
        engine.registerSystem(farmer);
    }

    /**
     * Creates and returns a tooltip with navigation instructions.
     *
     * @return a tooltip with navigation instructions
     */
    private Tooltip createNavigationHelpTooltip() {
        Tooltip helpTooltip = new Tooltip(width / 2 - 150, 70);
        helpTooltip.addLine("Navigation Controls:");
        helpTooltip.addLine("• Middle Mouse Button: Drag to pan camera");
        helpTooltip.addLine("• Shift + Left Mouse: Alternative pan camera");
        helpTooltip.addLine("• Mouse Wheel: Zoom in/out");
        helpTooltip.addLine("• Left Click: Select entities/buildings");
        helpTooltip.addLine("• Right Click: Move selected villager");
        helpTooltip.addLine("• Double-Click Villager: Drag villager");
        helpTooltip.addLine("• WASD: Alternative pan camera");
        helpTooltip.addLine("• H: Toggle this help display");
        helpTooltip.addLine("• R: Reset camera view");

        // Use a different style for the navigation help
        helpTooltip.setColors(
                new Vector4f(0.0f, 0.1f, 0.2f, 0.8f), // Dark blue background
                new Vector4f(0.9f, 0.9f, 1.0f, 1.0f)  // Light blue-white text
        );

        return helpTooltip;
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

            // Update FPS and TPS counters
            updateFps(now);
            updateTps(now);

            // Check if we should hide navigation help after timeout
            if (showNavigationHelp && System.currentTimeMillis() - navigationHelpTimer > NAVIGATION_HELP_DURATION) {
                showNavigationHelp = false;
            }

            // Render frame
            render();

            // Swap buffers and poll events
            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        // Clean up renderers
        entityRenderer.cleanup();
        buildingRenderer.cleanup();
        uiRenderer.cleanup();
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

    private void render() {
        // Clear the framebuffer
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        // Apply camera transformation
        camera.applyTransform();

        // Render buildings
        buildingRenderer.render(gameWorld.getAllBuildings(), selectedBuilding);

        // Render entities
        entityRenderer.render(gameWorld.getVillagers(), selectedVillager);

        // Reset camera for UI rendering
        camera.resetTransform();

        // Get the current tooltip from the mouse handler
        Tooltip tooltip = mouseHandler.getTooltip();

        // Override tooltip with navigation help if it's active
        if (showNavigationHelp) {
            tooltip = createNavigationHelpTooltip();
        }

        // Add camera status info for debugging if needed
        if (mouseHandler.isCameraDragging()) {
            // Add camera position info to tooltip if needed
            // This is optional but can be helpful for debugging
        }

        // Render UI elements
        uiRenderer.render(
                calendar,
                currentFps,
                currentTps,
                selectedVillager,
                selectedBuilding,
                selectedVillage,
                tooltip
        );
    }

    // com.example.societysim.engine.GameEngine interface implementation

    @Override
    public void resetSelection() {
        selectedVillager = null;
        selectedBuilding = null;
        selectedVillage = null;
    }

    @Override
    public void selectVillager(Villager villager) {
        selectedVillager = villager;
        selectedBuilding = null;
        selectedVillage = null;
    }

    @Override
    public void selectBuilding(Building building) {
        selectedBuilding = building;
        selectedVillager = null;
        selectedVillage = null;
    }

    @Override
    public void selectVillage(Village village) {
        selectedVillage = village;
        selectedVillager = null;
        selectedBuilding = null;
    }

    @Override
    public Building getSelectedBuilding() {
        return selectedBuilding;
    }

    @Override
    public Villager getSelectedVillager() {
        return selectedVillager;
    }

    @Override
    public Village getSelectedVillage() {
        return selectedVillage;
    }

    @Override
    public boolean hasSelectedFarm() {
        return selectedBuilding instanceof Farm;
    }

    @Override
    public void cycleFarmTaskMode() {
        switch (currentFarmTaskMode) {
            case AUTO:
                currentFarmTaskMode = FarmTaskMode.PLANT_ONLY;
                break;
            case PLANT_ONLY:
                currentFarmTaskMode = FarmTaskMode.HARVEST_ONLY;
                break;
            case HARVEST_ONLY:
                currentFarmTaskMode = FarmTaskMode.AUTO;
                break;
        }
    }

    @Override
    public void assignFarmersToFarm(Farm farm) {
        // Find all farmers
        List<Villager> farmers = new ArrayList<>();
        for (Villager villager : gameWorld.getVillagers()) {
            if ("Farmer".equals(villager.getRole())) {
                farmers.add(villager);
            }
        }

        // Move farmers to farm
        for (Villager farmer : farmers) {
            // Move to a random position within the farm
            float farmCenterX = farm.getX() + farm.getWidth() / 2;
            float farmCenterY = farm.getY() + farm.getHeight() / 2;
            float offsetX = (float)(Math.random() - 0.5) * farm.getWidth() * 0.6f;
            float offsetY = (float)(Math.random() - 0.5) * farm.getHeight() * 0.6f;

            farmer.moveTo(farmCenterX + offsetX, farmCenterY + offsetY);

            // Interrupt current task if not already at this farm
            if (!farmer.isAtBuilding(farm)) {
                farmer.interruptTask();
            }
        }
    }

    @Override
    public void sendWorkersToBuilding(Building building) {
        // Find all workers
        for (Villager villager : gameWorld.getVillagers()) {
            // Move worker to building
            float buildingCenterX = building.getX() + building.getWidth() / 2;
            float buildingCenterY = building.getY() + building.getHeight() / 2;

            villager.moveTo(buildingCenterX, buildingCenterY);

            // Interrupt current task
            villager.interruptTask();
        }
    }

    // Main program entry point
    public static void main(String[] args) {
        new GameApp().run();
    }
}