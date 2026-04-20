package com.example.iksnavigationapp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores the navigation graph consisting of Nodes and Edges.
 */
public class Graph {
    private Map<String, Node> nodes;
    private Map<String, List<Edge>> adjacencyList;

    public Graph() {
        this.nodes = new HashMap<>();
        this.adjacencyList = new HashMap<>();
    }

    public void addNode(Node node) {
        nodes.put(node.id, node);
        adjacencyList.putIfAbsent(node.id, new ArrayList<>());
    }

    /**
     * Connects two nodes and calculates the distance (weight) using the Haversine formula.
     */
    public void addConnection(String id1, String id2) {
        Node n1 = nodes.get(id1);
        Node n2 = nodes.get(id2);

        if (n1 != null && n2 != null) {
            double distance = calculateHaversine(n1.lat, n1.lon, n2.lat, n2.lon);
            adjacencyList.get(id1).add(new Edge(id2, distance));
            adjacencyList.get(id2).add(new Edge(id1, distance)); // Undirected connection
        }
    }

    private double calculateHaversine(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371000; // Earth radius in meters
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * Automatically connects all nodes that are within maxDistance meters of each other.
     * This creates a walkable mesh for dynamic routing.
     */
    public void autoConnectNodes(double maxDistance) {
        List<Node> nodeList = new ArrayList<>(nodes.values());
        for (int i = 0; i < nodeList.size(); i++) {
            for (int j = i + 1; j < nodeList.size(); j++) {
                Node n1 = nodeList.get(i);
                Node n2 = nodeList.get(j);
                double distance = calculateHaversine(n1.lat, n1.lon, n2.lat, n2.lon);
                
                if (distance <= maxDistance) {
                    // Check if they are already connected to avoid duplicates
                    if (!isAlreadyConnected(n1.id, n2.id)) {
                        adjacencyList.get(n1.id).add(new Edge(n2.id, distance));
                        adjacencyList.get(n2.id).add(new Edge(n1.id, distance));
                    }
                }
            }
        }
    }

    private boolean isAlreadyConnected(String id1, String id2) {
        for (Edge edge : adjacencyList.get(id1)) {
            if (edge.targetNodeId.equals(id2)) return true;
        }
        return false;
    }

    public Node getNode(String id) {
        return nodes.get(id);
    }

    public List<Edge> getEdges(String nodeId) {
        return adjacencyList.getOrDefault(nodeId, new ArrayList<>());
    }

    public List<String> getNodeIds() {
        return new ArrayList<>(nodes.keySet());
    }
}
