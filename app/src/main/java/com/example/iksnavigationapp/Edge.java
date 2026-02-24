package com.example.iksnavigationapp;

/**
 * Edge represents a connection between two landmarks in the navigation graph.
 * It stores the destination landmark index and the physical distance between them.
 */
public class Edge {
    public int to;
    public double distance;

    /**
     * Constructs an Edge pointing to a specific landmark with a defined distance.
     * This is used to build the adjacency list for the pathfinding algorithm.
     */
    public Edge(int to, double distance) {
        this.to = to;
        this.distance = distance;
    }
}
