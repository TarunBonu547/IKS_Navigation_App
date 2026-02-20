package com.example.iksnavigationapp;

/**
 * Represents a landmark on the map, with a name and x/y coordinates.
 */
public class Landmark {
    public String name;
    public float x;
    public float y;

    /**
     * Constructs a Landmark with the given name and coordinates.
     */
    public Landmark(String name, float x, float y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }


}
