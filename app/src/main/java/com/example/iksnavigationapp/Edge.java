package com.example.iksnavigationapp;

/**
 * Represents a directed edge in the navigation graph.
 * It connects one landmark to another with a specific distance (weight).
 */
public class Edge {
    public int to;
    public double distance;

    /**
     * Constructs an Edge.
     * @param to The index of the destination landmark in the landmarks list.
     * @param distance The physical distance between the landmarks.
     */
    public Edge(int to, double distance) {
        this.to = to;
        this.distance = distance;
    }
}
