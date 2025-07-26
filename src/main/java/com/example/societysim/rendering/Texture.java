package com.example.societysim.rendering;

import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.glGenerateMipmap;

/**
 * Represents an OpenGL texture loaded from an image file.
 * Supports PNG, JPG, and other common image formats.
 */
public class Texture {
    private int textureId;
    private int width;
    private int height;
    private boolean loaded = false;
    
    /**
     * Creates an empty texture.
     */
    public Texture() {
        this.textureId = 0;
    }
    
    /**
     * Loads a texture from the given file path.
     *
     * @param imagePath path to the image file
     * @return true if loaded successfully, false otherwise
     */
    public boolean loadFromFile(String imagePath) {
        if (loaded) {
            cleanup(); // Clean up previous texture
        }
        
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer channels = stack.mallocInt(1);
            
            // Load image data
            ByteBuffer imageData = STBImage.stbi_load(imagePath, w, h, channels, 4); // Force RGBA
            
            if (imageData == null) {
                System.err.println("Failed to load texture: " + imagePath);
                System.err.println("STB Error: " + STBImage.stbi_failure_reason());
                return false;
            }
            
            width = w.get(0);
            height = h.get(0);
            
            // Generate and bind texture
            textureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, textureId);
            
            // Set texture parameters
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            
            // Upload texture data
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, imageData);
            glGenerateMipmap(GL_TEXTURE_2D);
            
            // Free image data
            STBImage.stbi_image_free(imageData);
            
            // Unbind texture
            glBindTexture(GL_TEXTURE_2D, 0);
            
            loaded = true;
            System.out.println("Loaded texture: " + imagePath + " (" + width + "x" + height + ")");
            return true;
            
        } catch (Exception e) {
            System.err.println("Error loading texture: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Binds this texture for rendering.
     */
    public void bind() {
        if (loaded && textureId != 0) {
            glBindTexture(GL_TEXTURE_2D, textureId);
        }
    }
    
    /**
     * Unbinds any currently bound texture.
     */
    public static void unbind() {
        glBindTexture(GL_TEXTURE_2D, 0);
    }
    
    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        if (textureId != 0) {
            glDeleteTextures(textureId);
            textureId = 0;
            loaded = false;
        }
    }
    
    // Getters
    public int getTextureId() { return textureId; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isLoaded() { return loaded; }
}