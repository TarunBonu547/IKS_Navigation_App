package com.example.iksnavigationapp;

import org.mapsforge.core.model.LatLong;

/**
 * Represents a geographical landmark on the map.
 */
public class Landmark {
    public String name;
    public LatLong position;

    public Landmark(String name, LatLong position) {
        this.name = name;
        this.position = position;
    }

    public Landmark(String name, double lat, double lon) {
        this.name = name;
        this.position = new LatLong(lat, lon);
    }
}
