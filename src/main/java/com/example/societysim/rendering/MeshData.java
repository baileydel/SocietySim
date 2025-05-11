package com.example.societysim.rendering;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * Represents a mesh with vertices, indices and optional texture coordinates and colors.
 * This class is used to standardize mesh data across different renderable objects.
 */
public class MeshData {
    private FloatBuffer vertices;
    private IntBuffer indices;
    private FloatBuffer texCoords;
    private FloatBuffer colors;
    
    private final int vertexCount;
    private final int indexCount;
    
    /**
     * Creates a new mesh data object.
     * 
     * @param vertexData array of vertex data [x1,y1,z1, x2,y2,z2, ...]
     * @param indexData array of index data (triangles)
     * @param texCoordData optional texture coordinate data [u1,v1, u2,v2, ...] or null
     * @param colorData optional color data [r1,g1,b1,a1, r2,g2,b2,a2, ...] or null
     */
    public MeshData(float[] vertexData, int[] indexData, float[] texCoordData, float[] colorData) {
        // Create vertex buffer
        vertices = BufferUtils.createFloatBuffer(vertexData.length);
        vertices.put(vertexData).flip();
        vertexCount = vertexData.length / 3; // 3 floats per vertex (x,y,z)
        
        // Create index buffer
        indices = BufferUtils.createIntBuffer(indexData.length);
        indices.put(indexData).flip();
        indexCount = indexData.length;
        
        // Create texture coordinate buffer if provided
        if (texCoordData != null) {
            texCoords = BufferUtils.createFloatBuffer(texCoordData.length);
            texCoords.put(texCoordData).flip();
        }
        
        // Create color buffer if provided
        if (colorData != null) {
            colors = BufferUtils.createFloatBuffer(colorData.length);
            colors.put(colorData).flip();
        }
    }
    
    /**
     * Creates a simple quad mesh.
     * 
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @return a new mesh data for a quad
     */
    public static MeshData createQuad(float x, float y, float width, float height) {
        float[] vertices = {
            x, y, 0.0f,                // Top-left
            x + width, y, 0.0f,        // Top-right
            x + width, y + height, 0.0f, // Bottom-right
            x, y + height, 0.0f         // Bottom-left
        };
        
        int[] indices = {
            0, 1, 2,  // First triangle
            0, 2, 3   // Second triangle
        };
        
        float[] texCoords = {
            0.0f, 0.0f,  // Top-left
            1.0f, 0.0f,  // Top-right
            1.0f, 1.0f,  // Bottom-right
            0.0f, 1.0f   // Bottom-left
        };
        
        return new MeshData(vertices, indices, texCoords, null);
    }
    
    /**
     * Creates a circle mesh with the specified center and radius.
     * 
     * @param centerX the center x-coordinate
     * @param centerY the center y-coordinate
     * @param radius the radius
     * @param segments the number of segments
     * @return a new mesh data for a circle
     */
    public static MeshData createCircle(float centerX, float centerY, float radius, int segments) {
        // Need at least 3 segments to form a triangle
        segments = Math.max(3, segments);
        
        // Vertices include the center point plus one per segment
        float[] vertices = new float[(segments + 1) * 3];
        
        // Center point
        vertices[0] = centerX;
        vertices[1] = centerY;
        vertices[2] = 0.0f;
        
        // Generate points around the circle
        float angleStep = (float)(2.0f * Math.PI / segments);
        for (int i = 0; i < segments; i++) {
            float angle = i * angleStep;
            int idx = (i + 1) * 3;
            vertices[idx] = centerX + (float)Math.cos(angle) * radius;
            vertices[idx + 1] = centerY + (float)Math.sin(angle) * radius;
            vertices[idx + 2] = 0.0f;
        }
        
        // Generate indices for triangle fan
        int[] indices = new int[segments * 3];
        for (int i = 0; i < segments; i++) {
            indices[i * 3] = 0; // Center point
            indices[i * 3 + 1] = i + 1;
            indices[i * 3 + 2] = (i + 1) % segments + 1;
        }
        
        return new MeshData(vertices, indices, null, null);
    }
    
    // Getters for buffer access
    
    public FloatBuffer getVertices() {
        return vertices;
    }
    
    public IntBuffer getIndices() {
        return indices;
    }
    
    public FloatBuffer getTexCoords() {
        return texCoords;
    }
    
    public FloatBuffer getColors() {
        return colors;
    }
    
    public int getVertexCount() {
        return vertexCount;
    }
    
    public int getIndexCount() {
        return indexCount;
    }
    
    public boolean hasTexCoords() {
        return texCoords != null;
    }
    
    public boolean hasColors() {
        return colors != null;
    }
}