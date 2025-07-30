package com.example.societysim.rendering;

import com.example.societysim.engine.Camera;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.ui.UIManager;
import com.example.societysim.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.lwjgl.opengl.GL11.*;

/**
 * Dynamic rendering manager that handles the complete render pipeline.
 * Eliminates hardcoded render logic by using suppliers and dynamic object collection.
 */
public class RenderManager {
    
    private final Camera camera;
    private final WorldRenderer worldRenderer;
    private final UIManager uiManager;
    private final DebugOverlay debugOverlay;
    
    // Suppliers for dynamic renderable collection
    private final List<Supplier<List<? extends IRenderable>>> renderableSuppliers;
    
    // Suppliers for dynamic selection handling
    private final List<Supplier<Object>> selectionSuppliers;
    
    /**
     * Creates a new RenderManager.
     *
     * @param camera the camera for transformations
     * @param worldRenderer the world renderer for objects
     * @param uiManager the UI manager for interface rendering
     * @param debugOverlay the debug overlay for statistics
     */
    public RenderManager(Camera camera, WorldRenderer worldRenderer, UIManager uiManager, DebugOverlay debugOverlay) {
        this.camera = camera;
        this.worldRenderer = worldRenderer;
        this.uiManager = uiManager;
        this.debugOverlay = debugOverlay;
        this.renderableSuppliers = new ArrayList<>();
        this.selectionSuppliers = new ArrayList<>();
    }
    
    /**
     * Initializes OpenGL-dependent components on the render thread.
     * Must be called after OpenGL context is created.
     */
    public void initializeOpenGLComponents() {
        if (uiManager != null) {
            uiManager.initializeRenderer();
        }

        if (worldRenderer != null) {
            worldRenderer.initializeOpenGLResources();
        }

        System.out.println("RenderManager OpenGL components initialized");
    }
    
    /**
     * Registers a supplier that provides renderable objects.
     * This allows dynamic addition of new object types without modifying the render loop.
     *
     * @param supplier function that returns a list of renderable objects
     */
    public void registerRenderableSupplier(Supplier<List<? extends IRenderable>> supplier) {
        renderableSuppliers.add(supplier);
    }
    
    /**
     * Registers a supplier that provides selected objects.
     * This allows dynamic handling of selections without hardcoding object types.
     *
     * @param supplier function that returns a selected object (or null)
     */
    public void registerSelectionSupplier(Supplier<Object> supplier) {
        selectionSuppliers.add(supplier);
    }
    
    /**
     * Sets up the render manager with a game world.
     * Automatically registers suppliers for all known object types.
     *
     * @param gameWorld the game world to render
     */
    public void setupWithGameWorld(GameWorld gameWorld) {
        // Register all renderable object suppliers
        registerRenderableSupplier(gameWorld::getTrees);
        registerRenderableSupplier(gameWorld::getStones);
        registerRenderableSupplier(gameWorld::getWalls);
        registerRenderableSupplier(gameWorld::getAllBuildings);
        registerRenderableSupplier(gameWorld::getAllRenderableSubAreas);
        registerRenderableSupplier(gameWorld::getVillagers);
        registerRenderableSupplier(gameWorld::getVillages);
        
        // Register all selection suppliers
        registerSelectionSupplier(uiManager::getSelectedVillager);
        registerSelectionSupplier(uiManager::getSelectedBuilding);
        registerSelectionSupplier(uiManager::getSelectedFarm);
        registerSelectionSupplier(uiManager::getSelectedFarmPlot);
        registerSelectionSupplier(uiManager::getSelectedTree);
        registerSelectionSupplier(uiManager::getSelectedStone);
        registerSelectionSupplier(uiManager::getSelectedWall);
        registerSelectionSupplier(uiManager::getSelectedVillage);
    }
    
    /**
     * Performs the complete render cycle.
     * This method dynamically collects all renderables and selections.
     *
     * @param calendar the calendar system for UI rendering
     * @param windowWidth current window width
     * @param windowHeight current window height
     * @param currentFps current frames per second
     * @param currentTps current ticks per second
     */
    public void render(CalendarSystem calendar, int windowWidth, int windowHeight, double currentFps, double currentTps) {
        // Phase 1: Setup rendering state
        setupRenderState();
        
        // Phase 2: Collect and render world objects
        List<IRenderable> renderables = collectRenderables();
        renderWorldObjects(renderables);
        
        // Phase 3: Handle selections
        handleSelections();
        
        // Phase 4: Update statistics
        updateStatistics(renderables);
        
        // Phase 5: Render UI and debug info
        renderUI(calendar, windowWidth, windowHeight, currentFps, currentTps);
    }
    
    /**
     * Sets up initial rendering state.
     */
    private void setupRenderState() {
        // Clear the framebuffer
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        
        // Apply camera transformation
        camera.applyTransform();
    }
    
    /**
     * Dynamically collects all renderable objects using registered suppliers.
     *
     * @return list of all renderable objects
     */
    private List<IRenderable> collectRenderables() {
        List<IRenderable> renderables = new ArrayList<>();
        
        for (Supplier<List<? extends IRenderable>> supplier : renderableSuppliers) {
            try {
                List<? extends IRenderable> objects = supplier.get();
                if (objects != null) {
                    renderables.addAll(objects);
                }
            } catch (Exception e) {
                System.err.println("Error collecting renderables from supplier: " + e.getMessage());
            }
        }
        
        return renderables;
    }
    
    /**
     * Renders all world objects.
     *
     * @param renderables list of objects to render
     */
    private void renderWorldObjects(List<IRenderable> renderables) {
        worldRenderer.render(renderables);
    }
    
    /**
     * Dynamically handles object selections using registered suppliers.
     */
    private void handleSelections() {
        worldRenderer.clearSelection();
        
        for (Supplier<Object> supplier : selectionSuppliers) {
            try {
                Object selected = supplier.get();
                if (selected != null && selected instanceof IRenderable) {
                    // Select the object in the world renderer
                    IRenderable renderable = (IRenderable) selected;
                    worldRenderer.selectObject(renderable);
                }
            } catch (Exception e) {
                System.err.println("Error handling selection from supplier: " + e.getMessage());
            }
        }
    }
    
    /**
     * Updates rendering and culling statistics.
     *
     * @param renderables list of rendered objects
     */
    private void updateStatistics(List<IRenderable> renderables) {
        debugOverlay.updateStatistics(renderables, worldRenderer.getDrawCallCount());
        debugOverlay.updateCullingStatistics(
                worldRenderer.getCulledObjectCount(),
                worldRenderer.getTotalObjectCount()
        );
    }
    
    /**
     * Renders UI elements and debug information.
     *
     * @param calendar the calendar system for UI rendering
     * @param windowWidth current window width
     * @param windowHeight current window height
     * @param currentFps current frames per second
     * @param currentTps current ticks per second
     */
    private void renderUI(CalendarSystem calendar, int windowWidth, int windowHeight, double currentFps, double currentTps) {
        // Reset camera for UI rendering
        camera.resetTransform();
        
        // Render UI elements (tooltips, buttons, etc.)
        uiManager.render(calendar, currentFps, currentTps);
        
        // Render debug overlay
        debugOverlay.render(uiManager.getUIRenderer().getTextRenderer(), windowWidth, windowHeight, currentFps, currentTps);
    }
    
    /**
     * Cleans up rendering resources.
     */
    public void cleanup() {
        worldRenderer.cleanup();
    }
    
    /**
     * Gets the world renderer for external configuration.
     *
     * @return the world renderer
     */
    public WorldRenderer getWorldRenderer() {
        return worldRenderer;
    }
}