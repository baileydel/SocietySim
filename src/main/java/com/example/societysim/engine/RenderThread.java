package com.example.societysim.engine;

import com.example.societysim.rendering.RenderManager;
import org.lwjgl.glfw.GLFW;

import static org.lwjgl.opengl.GL11.*;

/**
 * Dedicated rendering thread that handles all OpenGL rendering operations.
 * Runs independently from the simulation thread for better performance.
 */
public class RenderThread extends Thread {
    private final Window window;
    private volatile RenderManager renderManager;
    private final CalendarSystem calendar;
    private final ThreadSafeStats stats;
    
    // Thread control
    private volatile boolean running = true;
    private volatile boolean shouldRender = true;
    private volatile boolean renderManagerReady = false;
    
    // Frame timing
    private static final long TARGET_FPS = 60;
    private static final long FRAME_TIME_NS = 1_000_000_000L / TARGET_FPS;
    private long lastFrameTime = 0;
    private int frameCount = 0;
    private double currentFps = 0;
    private long lastFpsTime = 0;
    
    public RenderThread(Window window, CalendarSystem calendar, ThreadSafeStats stats) {
        super("RenderThread");
        this.window = window;
        this.renderManager = null; // Will be set later
        this.calendar = calendar;
        this.stats = stats;
        setDaemon(true); // Ensure thread doesn't prevent JVM shutdown
    }
    
    @Override
    public void run() {
        System.out.println("Render thread started");
        
        try {
            // Initialize OpenGL context on this thread
            window.makeContextCurrent();

            // Set the clear color and enable blending
            glClearColor(0.1f, 0.1f, 0.1f, 0.0f);
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            
            System.out.println("OpenGL context initialized on render thread");
            
            // Load textures and other OpenGL resources on render thread
            initializeOpenGLResources();
        } catch (Exception e) {
            System.err.println("Failed to initialize OpenGL context on render thread: " + e.getMessage());
            e.printStackTrace();
            return;
        }
        
        // Initialize timing
        lastFrameTime = System.nanoTime();
        lastFpsTime = lastFrameTime;
        
        // Wait for render manager to be ready
        while (!renderManagerReady && running) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        if (!running) {
            System.out.println("Render thread stopped before render manager was ready");
            return;
        }
        
        System.out.println("Render manager is ready, starting render loop");
        
        // Main rendering loop
        while (running && !window.shouldClose()) {
            long now = System.nanoTime();
            
            // Cap frame rate to target FPS
            if (now - lastFrameTime >= FRAME_TIME_NS) {
                if (shouldRender && renderManager != null) {
                    render(now);
                    window.swapBuffers();
                }
                
                lastFrameTime = now;
                updateFps(now);
            } else {
                // Sleep briefly to avoid busy waiting
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        System.out.println("Render thread stopped");
    }
    
    /**
     * Performs the actual rendering.
     */
    private void render(long now) {
        // Get current TPS from simulation thread (thread-safe)
        double currentTps = stats.getTps();
        
        // Render the frame
        renderManager.render(calendar, window.getWidth(), window.getHeight(), currentFps, currentTps);
    }
    
    /**
     * Updates FPS counter.
     */
    private void updateFps(long now) {
        frameCount++;
        if (now - lastFpsTime >= 1_000_000_000L) {
            currentFps = frameCount * 1_000_000_000.0 / (now - lastFpsTime);
            stats.updateFps(currentFps); // Update thread-safe stats
            frameCount = 0;
            lastFpsTime = now;
        }
    }
    
    
    /**
     * Stops the render thread gracefully.
     */
    public void stopRendering() {
        running = false;
    }
    
    /**
     * Enables or disables rendering.
     */
    public void setRenderingEnabled(boolean enabled) {
        shouldRender = enabled;
    }
    
    /**
     * Initializes OpenGL resources that must be loaded on the render thread.
     */
    private void initializeOpenGLResources() {
        try {
            // Preload textures to avoid loading during rendering
            com.example.societysim.entity.Villager.loadVillagerTexture();
            System.out.println("OpenGL resources loaded on render thread");
        } catch (Exception e) {
            System.err.println("Error loading OpenGL resources: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Initializes UI components that require OpenGL context.
     */
    private void initializeUIComponents() {
        // This will be called when the render manager is set
        // UI initialization happens through the render manager
    }
    
    /**
     * Sets the render manager and signals that rendering can begin.
     */
    public void setRenderManager(RenderManager renderManager) {
        this.renderManager = renderManager;
        
        // Initialize OpenGL components now that we have the render manager
        if (this.renderManager != null) {
            this.renderManager.initializeOpenGLComponents();
        }
        
        this.renderManagerReady = true;
        System.out.println("Render manager set on render thread");
    }

    /**
     * Gets the current FPS from the render thread.
     */
    public double getCurrentFps() {
        return currentFps;
    }
}