package com.example.iksnavigationapp;

/**
 * Represents a navigation point (Landmark/Node) in the graph.
 */
public class Node {
    public String id;
    public double lat;
    public double lon;

    public Node(String id, double lat, double lon) {
        this.id = id;
        this.lat = lat;
        this.lon = lon;
    }
}
