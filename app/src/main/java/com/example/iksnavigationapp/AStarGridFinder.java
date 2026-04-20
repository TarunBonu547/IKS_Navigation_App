package com.example.iksnavigationapp;

import org.mapsforge.core.model.LatLong;
import java.util.*;

/**
 * AStarGridFinder implements the A* pathfinding algorithm on a MapGrid.
 * It supports 8-way movement (horizontal, vertical, and diagonal).
 */
public class AStarGridFinder {

    private final MapGrid mapGrid;

    public AStarGridFinder(MapGrid mapGrid) {
        this.mapGrid = mapGrid;
    }

    /**
     * Finds a path between two geographic coordinates using A*.
     * @return A list of LatLong coordinates representing the path, or an empty list if no path exists.
     */
    public List<LatLong> findPath(double startLat, double startLon, double endLat, double endLon) {
        int[] startIdx = mapGrid.getIndices(startLat, startLon);
        int[] endIdx = mapGrid.getIndices(endLat, endLon);

        int startRow = startIdx[0];
        int startCol = startIdx[1];
        int endRow = endIdx[0];
        int endCol = endIdx[1];

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        Set<Long> closedSet = new HashSet<>();
        Map<Long, Node> allNodes = new HashMap<>();

        Node startNode = new Node(startRow, startCol);
        startNode.g = 0;
        startNode.h = calculateHeuristic(startRow, startCol, endRow, endCol);
        startNode.f = startNode.g + startNode.h;

        openSet.add(startNode);
        allNodes.put(hash(startRow, startCol), startNode);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            long currentHash = hash(current.row, current.col);
            if (closedSet.contains(currentHash)) {
                continue;
            }
            closedSet.add(currentHash);

            if (current.row == endRow && current.col == endCol) {
                return reconstructPath(current);
            }

            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) continue;

                    int neighborRow = current.row + dr;
                    int neighborCol = current.col + dc;

                    if (mapGrid.isWalkable(neighborRow, neighborCol)) {
                        long neighborHash = hash(neighborRow, neighborCol);
                        if (closedSet.contains(neighborHash)) {
                            continue;
                        }
                        double moveCost = (dr == 0 || dc == 0) ? 1.0 : 1.414;
                        double tentativeG = current.g + moveCost;

                        Node neighbor = allNodes.get(neighborHash);
                        if (neighbor == null) {
                            neighbor = new Node(neighborRow, neighborCol);
                            allNodes.put(neighborHash, neighbor);
                        }

                        if (tentativeG < neighbor.g) {
                            neighbor.parent = current;
                            neighbor.g = tentativeG;
                            neighbor.h = calculateHeuristic(neighborRow, neighborCol, endRow, endCol);
                            neighbor.f = neighbor.g + neighbor.h;
                            // Reinsert even if already present so the queue order reflects the new score.
                            openSet.add(neighbor);
                        }
                    }
                }
            }
        }

        return Collections.emptyList();
    }

    private double calculateHeuristic(int r1, int c1, int r2, int c2) {
        // Octile distance for 8-way movement
        double dr = Math.abs(r1 - r2);
        double dc = Math.abs(c1 - c2);
        return (dr + dc) + (1.414 - 2) * Math.min(dr, dc);
    }

    private List<LatLong> reconstructPath(Node endNode) {
        LinkedList<LatLong> path = new LinkedList<>();
        Node current = endNode;
        while (current != null) {
            path.addFirst(mapGrid.getLatLong(current.row, current.col));
            current = current.parent;
        }
        return path;
    }

    private long hash(int row, int col) {
        return (((long) row) << 32) ^ (col & 0xffffffffL);
    }

    private static class Node {
        int row, col;
        double f = Double.MAX_VALUE;
        double g = Double.MAX_VALUE;
        double h = 0;
        Node parent = null;

        Node(int row, int col) {
            this.row = row;
            this.col = col;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Node)) return false;
            Node node = (Node) o;
            return row == node.row && col == node.col;
        }

        @Override
        public int hashCode() {
            return Objects.hash(row, col);
        }
    }
}
