package com.example.iksnavigationapp;

/**
 * Represents a connection between two Nodes in the navigation graph.
 */
public class Edge {
    public String targetNodeId;
    public double weight;

    public Edge(String targetNodeId, double weight) {
        this.targetNodeId = targetNodeId;
        this.weight = weight;
    }
}
