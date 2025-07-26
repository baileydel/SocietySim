package com.example.societysim.engine;

import com.example.societysim.engine.input.InputHandler;
import com.example.societysim.engine.input.MouseHandler;
import com.example.societysim.ui.UIManager;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Handles GLFW window creation, configuration, and management.
 * Encapsulates all window-related operations for the game.
 */
public class Window {
    
    // Default window dimensions
    public static final int DEFAULT_WIDTH = 800;
    public static final int DEFAULT_HEIGHT = 600;
    
    // Window dimensions
    private int width;
    private int height;
    private String title;
    
    // The window handle
    private long windowHandle;
    
    // Components that need to be notified of window events
    private Camera camera;
    private UIManager uiManager;
    private InputHandler inputHandler;
    private MouseHandler mouseHandler;
    
    /**
     * Creates a new Window instance with default dimensions.
     *
     * @param title  window title
     * @param camera the camera for viewport updates
     * @param uiManager the UI manager for window size updates
     * @param inputHandler the input handler for key callbacks
     * @param mouseHandler the mouse handler for mouse callbacks
     */
    public Window(String title, Camera camera, UIManager uiManager, 
                 InputHandler inputHandler, MouseHandler mouseHandler) {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT, title, camera, uiManager, inputHandler, mouseHandler);
    }
    
    /**
     * Creates a new Window instance.
     *
     * @param width  initial window width
     * @param height initial window height
     * @param title  window title
     * @param camera the camera for viewport updates
     * @param uiManager the UI manager for window size updates
     * @param inputHandler the input handler for key callbacks
     * @param mouseHandler the mouse handler for mouse callbacks
     */
    public Window(int width, int height, String title, Camera camera, UIManager uiManager, 
                 InputHandler inputHandler, MouseHandler mouseHandler) {
        this.width = width;
        this.height = height;
        this.title = title;
        this.camera = camera;
        this.uiManager = uiManager;
        this.inputHandler = inputHandler;
        this.mouseHandler = mouseHandler;
    }
    
    /**
     * Initializes GLFW and creates the window.
     * Sets up all necessary callbacks and configurations.
     *
     * @throws IllegalStateException if GLFW initialization fails
     * @throws RuntimeException if window creation fails
     */
    public void initialize() {
        // Setup an error callback
        GLFWErrorCallback.createPrint(System.err).set();
        
        // Initialize GLFW
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }
        
        // Configure GLFW
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        
        // Create the window
        windowHandle = glfwCreateWindow(width, height, title, NULL, NULL);
        if (windowHandle == NULL) {
            throw new RuntimeException("Failed to create the GLFW window");
        }
        
        setupCallbacks();
        centerWindow();
        finalizeSetup();
    }
    
    /**
     * Sets up GLFW callbacks for the window.
     */
    private void setupCallbacks() {
        // Setup key callback - delegate all key handling to InputHandler
        if (inputHandler != null) {
            glfwSetKeyCallback(windowHandle, (window, key, scancode, action, mods) -> {
                inputHandler.handleKeyInput(window, key, scancode, action, mods);
            });
        }
        
        // Setup resize callback
        glfwSetFramebufferSizeCallback(windowHandle, (window, width, height) -> {
            this.width = width;
            this.height = height;
            glViewport(0, 0, width, height);
            
            // Update camera and UI
            if (camera != null) {
                camera.updateViewport(width, height);
            }
            if (uiManager != null) {
                uiManager.updateWindowSize(width, height);
            }
        });
        
        // Setup mouse callbacks through MouseHandler
        if (mouseHandler != null) {
            mouseHandler.setupMouseCallbacks(windowHandle);
        }
    }
    
    /**
     * Centers the window on the primary monitor.
     */
    private void centerWindow() {
        // Get the thread stack and push a new frame
        try (MemoryStack stack = stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);
            
            // Get the window size
            glfwGetWindowSize(windowHandle, pWidth, pHeight);
            
            // Get the resolution of the primary monitor
            GLFWVidMode vidmode = glfwGetVideoMode(glfwGetPrimaryMonitor());
            
            // Center the window
            glfwSetWindowPos(
                    windowHandle,
                    (vidmode.width() - pWidth.get(0)) / 2,
                    (vidmode.height() - pHeight.get(0)) / 2
            );
        } // the stack frame is popped automatically
    }
    
    /**
     * Finalizes window setup by making context current and showing the window.
     */
    private void finalizeSetup() {
        // Make the OpenGL context current
        glfwMakeContextCurrent(windowHandle);
        
        // Disable v-sync (set to 0)
        glfwSwapInterval(0);
        
        // Make the window visible
        glfwShowWindow(windowHandle);
        
        // Initialize OpenGL capabilities
        GL.createCapabilities();
    }
    
    /**
     * Checks if the window should close.
     *
     * @return true if the window should close
     */
    public boolean shouldClose() {
        return glfwWindowShouldClose(windowHandle);
    }
    
    /**
     * Swaps the front and back buffers.
     */
    public void swapBuffers() {
        glfwSwapBuffers(windowHandle);
    }
    
    /**
     * Polls for window events.
     */
    public void pollEvents() {
        glfwPollEvents();
    }
    
    /**
     * Destroys the window and cleans up resources.
     */
    public void destroy() {
        // Free the window callbacks and destroy the window
        org.lwjgl.glfw.Callbacks.glfwFreeCallbacks(windowHandle);
        glfwDestroyWindow(windowHandle);
        
        // Terminate GLFW and free the error callback
        glfwTerminate();
        GLFWErrorCallback callback = glfwSetErrorCallback(null);
        if (callback != null) {
            callback.free();
        }
    }
    
    /**
     * Gets the window handle.
     *
     * @return the GLFW window handle
     */
    public long getHandle() {
        return windowHandle;
    }
    
    /**
     * Gets the current window width.
     *
     * @return window width
     */
    public int getWidth() {
        return width;
    }
    
    /**
     * Gets the current window height.
     *
     * @return window height
     */
    public int getHeight() {
        return height;
    }
    
    /**
     * Gets the window title.
     *
     * @return window title
     */
    public String getTitle() {
        return title;
    }
    
    /**
     * Sets the UI manager after it's been created (for cases where it needs OpenGL context).
     *
     * @param uiManager the UI manager to set
     */
    public void setUIManager(UIManager uiManager) {
        this.uiManager = uiManager;
    }
}