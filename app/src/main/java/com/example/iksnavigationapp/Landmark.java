package com.example.iksnavigationapp;

/**
 * Landmark represents a specific point of interest on the navigation map.
 * It stores the name of the location and its relative X and Y coordinates for rendering.
 */
public class Landmark {
    public String name;
    public float x;
    public float y;

    /**
     * Constructs a new Landmark with the specified name and map coordinates.
     * This data is used by the IKSMapView to position the landmark on the screen.
     */
    public Landmark(String name, float x, float y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }


}
