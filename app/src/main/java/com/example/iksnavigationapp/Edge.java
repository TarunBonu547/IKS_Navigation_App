package com.example.iksnavigationapp;

/**
 * Represents an edge in the graph, connecting two landmarks with a given distance.
 */
public class Edge {
    public int to;
    public double distance;

    /**
     * Constructs an Edge with the given destination and distance.
     */
    public Edge(int to, double distance) {
        this.to = to;
        this.distance = distance;
    }
}
