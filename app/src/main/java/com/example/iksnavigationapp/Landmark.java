package com.example.iksnavigationapp;

/**
 * Represents a geographical landmark on the map.
 * It stores the name and coordinates (latitude and longitude) of the landmark.
 */
public class Landmark {
    public String name;
    public double x;
    public double y;

    /**
     * Constructs a Landmark.
     * @param name The display name of the landmark.
     * @param x The latitude or X-coordinate of the landmark.
     * @param y The longitude or Y-coordinate of the landmark.
     */
    public Landmark(String name, double x, double y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }


}
