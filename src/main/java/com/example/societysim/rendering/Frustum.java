package com.example.societysim.rendering;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Represents a view frustum for culling objects outside the camera's view.
 * Extracts and stores the six frustum planes from the combined projection-view matrix.
 */
public class Frustum {
    // The six frustum planes
    private final Vector4f[] planes = new Vector4f[6];
    
    // Indices for the planes array
    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final int BOTTOM = 2;
    public static final int TOP = 3;
    public static final int NEAR = 4;
    public static final int FAR = 5;
    
    /**
     * Creates a new frustum with uninitialized planes.
     */
    public Frustum() {
        // Initialize planes
        for (int i = 0; i < 6; i++) {
            planes[i] = new Vector4f();
        }
    }
    
    /**
     * Updates the frustum planes based on the current projection-view matrix.
     *
     * @param projectionViewMatrix the combined projection-view matrix
     */
    public void update(Matrix4f projectionViewMatrix) {
        // Extract the planes from the projection-view matrix
        // Left plane
        planes[LEFT].x = projectionViewMatrix.m03() + projectionViewMatrix.m00();
        planes[LEFT].y = projectionViewMatrix.m13() + projectionViewMatrix.m10();
        planes[LEFT].z = projectionViewMatrix.m23() + projectionViewMatrix.m20();
        planes[LEFT].w = projectionViewMatrix.m33() + projectionViewMatrix.m30();
        
        // Right plane
        planes[RIGHT].x = projectionViewMatrix.m03() - projectionViewMatrix.m00();
        planes[RIGHT].y = projectionViewMatrix.m13() - projectionViewMatrix.m10();
        planes[RIGHT].z = projectionViewMatrix.m23() - projectionViewMatrix.m20();
        planes[RIGHT].w = projectionViewMatrix.m33() - projectionViewMatrix.m30();
        
        // Bottom plane
        planes[BOTTOM].x = projectionViewMatrix.m03() + projectionViewMatrix.m01();
        planes[BOTTOM].y = projectionViewMatrix.m13() + projectionViewMatrix.m11();
        planes[BOTTOM].z = projectionViewMatrix.m23() + projectionViewMatrix.m21();
        planes[BOTTOM].w = projectionViewMatrix.m33() + projectionViewMatrix.m31();
        
        // Top plane
        planes[TOP].x = projectionViewMatrix.m03() - projectionViewMatrix.m01();
        planes[TOP].y = projectionViewMatrix.m13() - projectionViewMatrix.m11();
        planes[TOP].z = projectionViewMatrix.m23() - projectionViewMatrix.m21();
        planes[TOP].w = projectionViewMatrix.m33() - projectionViewMatrix.m31();
        
        // Near plane
        planes[NEAR].x = projectionViewMatrix.m03() + projectionViewMatrix.m02();
        planes[NEAR].y = projectionViewMatrix.m13() + projectionViewMatrix.m12();
        planes[NEAR].z = projectionViewMatrix.m23() + projectionViewMatrix.m22();
        planes[NEAR].w = projectionViewMatrix.m33() + projectionViewMatrix.m32();
        
        // Far plane
        planes[FAR].x = projectionViewMatrix.m03() - projectionViewMatrix.m02();
        planes[FAR].y = projectionViewMatrix.m13() - projectionViewMatrix.m12();
        planes[FAR].z = projectionViewMatrix.m23() - projectionViewMatrix.m22();
        planes[FAR].w = projectionViewMatrix.m33() - projectionViewMatrix.m32();
        
        // Normalize the planes
        for (int i = 0; i < 6; i++) {
            float length = (float) Math.sqrt(planes[i].x * planes[i].x + 
                                             planes[i].y * planes[i].y + 
                                             planes[i].z * planes[i].z);
            planes[i].x /= length;
            planes[i].y /= length;
            planes[i].z /= length;
            planes[i].w /= length;
        }
    }
    
    /**
     * Tests if a point is inside the frustum.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param z the z-coordinate
     * @return true if the point is inside the frustum
     */
    public boolean pointInFrustum(float x, float y, float z) {
        for (int i = 0; i < 6; i++) {
            if (planes[i].x * x + planes[i].y * y + planes[i].z * z + planes[i].w <= 0) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Tests if a sphere is inside or intersects the frustum.
     *
     * @param x the x-coordinate of the sphere center
     * @param y the y-coordinate of the sphere center
     * @param z the z-coordinate of the sphere center
     * @param radius the radius of the sphere
     * @return true if the sphere is inside or intersects the frustum
     */
    public boolean sphereInFrustum(float x, float y, float z, float radius) {
        for (int i = 0; i < 6; i++) {
            if (planes[i].x * x + planes[i].y * y + planes[i].z * z + planes[i].w <= -radius) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Tests if a box is inside or intersects the frustum.
     *
     * @param x the x-coordinate of the box center
     * @param y the y-coordinate of the box center
     * @param z the z-coordinate of the box center
     * @param halfWidth half the width of the box
     * @param halfHeight half the height of the box
     * @param halfDepth half the depth of the box
     * @return true if the box is inside or intersects the frustum
     */
    public boolean boxInFrustum(float x, float y, float z, float halfWidth, float halfHeight, float halfDepth) {
        for (int i = 0; i < 6; i++) {
            Vector3f normal = new Vector3f(planes[i].x, planes[i].y, planes[i].z);
            
            // Calculate the positive vertex
            float px = x;
            float py = y;
            float pz = z;
            
            if (normal.x >= 0) {
                px += halfWidth;
            } else {
                px -= halfWidth;
            }
            
            if (normal.y >= 0) {
                py += halfHeight;
            } else {
                py -= halfHeight;
            }
            
            if (normal.z >= 0) {
                pz += halfDepth;
            } else {
                pz -= halfDepth;
            }
            
            // Check if the positive vertex is outside
            if (planes[i].x * px + planes[i].y * py + planes[i].z * pz + planes[i].w < 0) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Tests if an axis-aligned rectangle is inside or intersects the frustum.
     * This is optimized for 2D objects with z=0.
     *
     * @param x the x-coordinate of the rectangle's top-left corner
     * @param y the y-coordinate of the rectangle's top-left corner
     * @param width the width of the rectangle
     * @param height the height of the rectangle
     * @return true if the rectangle is inside or intersects the frustum
     */
    public boolean rectInFrustum(float x, float y, float width, float height) {
        // Calculate center and half-dimensions
        float centerX = x + width / 2;
        float centerY = y + height / 2;
        float halfWidth = width / 2;
        float halfHeight = height / 2;
        
        // Use box test with z=0 and small depth
        return boxInFrustum(centerX, centerY, 0, halfWidth, halfHeight, 0.1f);
    }
}