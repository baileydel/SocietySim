package com.example.societysim.rendering;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages loading and caching of textures.
 * Prevents duplicate loading of the same texture file.
 */
public class TextureManager {
    private static TextureManager instance;
    private final Map<String, Texture> textureCache = new HashMap<>();
    
    private TextureManager() {
        // Private constructor for singleton
    }
    
    /**
     * Gets the singleton instance of the texture manager.
     *
     * @return the texture manager instance
     */
    public static TextureManager getInstance() {
        if (instance == null) {
            instance = new TextureManager();
        }
        return instance;
    }
    
    /**
     * Loads a texture from file or returns cached version.
     *
     * @param imagePath path to the image file
     * @return the loaded texture, or null if loading failed
     */
    public Texture loadTexture(String imagePath) {
        // Check if texture is already loaded
        if (textureCache.containsKey(imagePath)) {
            Texture cached = textureCache.get(imagePath);
            if (cached.isLoaded()) {
                return cached;
            } else {
                // Remove invalid cached texture
                textureCache.remove(imagePath);
            }
        }
        
        // Load new texture
        Texture texture = new Texture();
        if (texture.loadFromFile(imagePath)) {
            textureCache.put(imagePath, texture);
            return texture;
        }
        
        return null; // Loading failed
    }
    
    /**
     * Gets a texture from cache without loading.
     *
     * @param imagePath path to the image file
     * @return the cached texture, or null if not found
     */
    public Texture getTexture(String imagePath) {
        return textureCache.get(imagePath);
    }
    
    /**
     * Checks if a texture is loaded and cached.
     *
     * @param imagePath path to the image file
     * @return true if texture is cached and loaded
     */
    public boolean isTextureLoaded(String imagePath) {
        Texture texture = textureCache.get(imagePath);
        return texture != null && texture.isLoaded();
    }
    
    /**
     * Cleans up all loaded textures.
     */
    public void cleanup() {
        for (Texture texture : textureCache.values()) {
            texture.cleanup();
        }
        textureCache.clear();
    }
    
    /**
     * Gets the number of loaded textures.
     *
     * @return the number of cached textures
     */
    public int getTextureCount() {
        return textureCache.size();
    }
    
    /**
     * Gets statistics about loaded textures.
     *
     * @return a string containing texture statistics
     */
    public String getStatistics() {
        int loadedCount = (int) textureCache.values().stream().mapToLong(t -> t.isLoaded() ? 1 : 0).sum();
        return String.format("Textures: %d loaded, %d total cached", loadedCount, textureCache.size());
    }
}