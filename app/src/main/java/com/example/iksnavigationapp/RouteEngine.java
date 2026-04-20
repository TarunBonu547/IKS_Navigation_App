package com.example.iksnavigationapp;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * RouteEngine implements Dijkstra's Algorithm to find the shortest path between Nodes in a Graph.
 * Optimized for performance using a PriorityQueue.
 */
public class RouteEngine {

    /**
     * Finds the shortest path asynchronously using CompletableFuture.
     * This ensures the UI thread of the Asus Vivobook remains responsive.
     */
    public static CompletableFuture<List<Node>> findPathAsync(Graph graph, String startId, String endId) {
        return CompletableFuture.supplyAsync(() -> findShortestPath(graph, startId, endId));
    }

    /**
     * Core Dijkstra's Algorithm implementation.
     */
    public static List<Node> findShortestPath(Graph graph, String startId, String endId) {
        if (graph.getNode(startId) == null || graph.getNode(endId) == null) {
            return Collections.emptyList();
        }

        if (startId.equals(endId)) {
            List<Node> path = new ArrayList<>();
            path.add(graph.getNode(startId));
            return path;
        }

        // Distance map to track the shortest distance to each node
        Map<String, Double> distances = new HashMap<>();
        // Predecessor map to reconstruct the path
        Map<String, String> predecessors = new HashMap<>();
        // PriorityQueue to always explore the node with the smallest distance
        PriorityQueue<NodeDistance> pq = new PriorityQueue<>(Comparator.comparingDouble(nd -> nd.distance));

        distances.put(startId, 0.0);
        pq.add(new NodeDistance(startId, 0.0));

        while (!pq.isEmpty()) {
            NodeDistance current = pq.poll();
            String u = current.nodeId;

            // Goal reached
            if (u.equals(endId)) break;

            // Skip if we found a better path already
            if (current.distance > distances.getOrDefault(u, Double.MAX_VALUE)) continue;

            for (Edge edge : graph.getEdges(u)) {
                String v = edge.targetNodeId;
                double weight = edge.weight;
                double distanceThroughU = distances.get(u) + weight;

                if (distanceThroughU < distances.getOrDefault(v, Double.MAX_VALUE)) {
                    distances.put(v, distanceThroughU);
                    predecessors.put(v, u);
                    pq.add(new NodeDistance(v, distanceThroughU));
                }
            }
        }

        return reconstructPath(graph, predecessors, endId);
    }

    private static List<Node> reconstructPath(Graph graph, Map<String, String> predecessors, String endId) {
        LinkedList<Node> path = new LinkedList<>();
        String step = endId;

        // Check if a path exists
        if (predecessors.get(step) == null) {
            return Collections.emptyList();
        }

        path.add(graph.getNode(step));
        while (predecessors.get(step) != null) {
            step = predecessors.get(step);
            path.addFirst(graph.getNode(step));
        }
        return path;
    }

    /**
     * Helper class for PriorityQueue entries.
     */
    private static class NodeDistance {
        String nodeId;
        double distance;

        NodeDistance(String nodeId, double distance) {
            this.nodeId = nodeId;
            this.distance = distance;
        }
    }
}
