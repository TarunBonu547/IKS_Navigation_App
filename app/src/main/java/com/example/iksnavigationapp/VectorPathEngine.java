package com.example.iksnavigationapp;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.mapsforge.core.model.LatLong;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * VectorPathEngine implements a potential-field based pathfinding using a cost map.
 * It uses a simplified Fast Marching Method (FMM) approach to find smooth paths
 * within walkable polygons.
 */
public class VectorPathEngine {
    private final NavSurface navSurface;
    private final GeometryFactory geometryFactory;
    private final double resolution = 1.0; // 1 meter resolution for the cost map

    public VectorPathEngine(NavSurface navSurface) {
        this.navSurface = navSurface;
        this.geometryFactory = new GeometryFactory();
    }

    /**
     * Finds a smooth path from start to end by following the gradient of a cost field.
     */
    public List<LatLong> findVectorPath(LatLong start, LatLong end) {
        // 1. Define the bounds for the local cost map
        double minLat = Math.min(start.latitude, end.latitude) - 0.001;
        double maxLat = Math.max(start.latitude, end.latitude) + 0.001;
        double minLon = Math.min(start.longitude, end.longitude) - 0.001;
        double maxLon = Math.max(start.longitude, end.longitude) + 0.001;

        MapGrid localGrid = new MapGrid(minLat, minLon, maxLat, maxLon);
        int rows = localGrid.getRows();
        int cols = localGrid.getCols();
        double[][] arrivalTimes = new double[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                arrivalTimes[i][j] = Double.POSITIVE_INFINITY;
            }
        }

        // 2. Initialize FMM from the destination (End Point)
        int[] endIdx = localGrid.getIndices(end.latitude, end.longitude);
        if (endIdx[0] < 0 || endIdx[0] >= rows || endIdx[1] < 0 || endIdx[1] >= cols) return Collections.emptyList();

        PriorityQueue<Node> openSet = new PriorityQueue<>((a, b) -> Double.compare(a.time, b.time));
        arrivalTimes[endIdx[0]][endIdx[1]] = 0;
        openSet.add(new Node(endIdx[0], endIdx[1], 0));

        // 3. Fast Marching to propagate "time" (distance weighted by cost)
        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (current.time > arrivalTimes[current.row][current.col]) continue;

            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) continue;
                    int nr = current.row + dr;
                    int nc = current.col + dc;

                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols) {
                        LatLong pos = localGrid.getLatLong(nr, nc);
                        double cost = navSurface.isInsideWalkableArea(pos) ? 1.0 : 100.0;
                        double weight = (dr == 0 || dc == 0) ? 1.0 : 1.414;
                        double newTime = current.time + (cost * weight);

                        if (newTime < arrivalTimes[nr][nc]) {
                            arrivalTimes[nr][nc] = newTime;
                            openSet.add(new Node(nr, nc, newTime));
                        }
                    }
                }
            }
        }

        // 4. Gradient Descent from start to end
        return computeGradientPath(localGrid, arrivalTimes, start, end);
    }

    private List<LatLong> computeGradientPath(MapGrid grid, double[][] arrivalTimes, LatLong start, LatLong end) {
        List<LatLong> path = new ArrayList<>();
        int[] currentIdx = grid.getIndices(start.latitude, start.longitude);
        int rows = grid.getRows();
        int cols = grid.getCols();

        int maxSteps = rows * cols;
        int step = 0;

        while (step < maxSteps) {
            path.add(grid.getLatLong(currentIdx[0], currentIdx[1]));
            
            // Check if reached destination
            int[] destIdx = grid.getIndices(end.latitude, end.longitude);
            if (Math.abs(currentIdx[0] - destIdx[0]) <= 1 && Math.abs(currentIdx[1] - destIdx[1]) <= 1) {
                path.add(end);
                break;
            }

            // Move to neighbor with minimum arrival time (steepest descent)
            int bestR = -1, bestC = -1;
            double minTime = arrivalTimes[currentIdx[0]][currentIdx[1]];

            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = currentIdx[0] + dr;
                    int nc = currentIdx[1] + dc;
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols) {
                        if (arrivalTimes[nr][nc] < minTime) {
                            minTime = arrivalTimes[nr][nc];
                            bestR = nr;
                            bestC = nc;
                        }
                    }
                }
            }

            if (bestR == -1) break; // Trapped in local minimum
            currentIdx[0] = bestR;
            currentIdx[1] = bestC;
            step++;
        }

        return path;
    }

    private static class Node {
        int row, col;
        double time;
        Node(int r, int c, double t) { this.row = r; this.col = c; this.time = t; }
    }
}
