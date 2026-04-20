package com.example.iksnavigationapp;

import org.mapsforge.core.model.LatLong;
import org.mapsforge.core.util.LatLongUtils;

/**
 * MapGrid represents the geographic area as a 2D occupancy grid.
 * Each cell is a 2-meter square, used for GPS-independent pathfinding.
 */
public class MapGrid {
    private final int[][] grid;
    private final double originLat;
    private final double originLon;
    private final double cellSize = 2.0; // 2 meters
    private final int rows;
    private final int cols;

    // Approximations for latitude/longitude to meters at ~17.27 degrees N
    private static final double METERS_PER_DEGREE_LAT = 111320.0;
    private static final double METERS_PER_DEGREE_LON = 106300.0;

    public MapGrid(double minLat, double minLon, double maxLat, double maxLon) {
        this.originLat = minLat;
        this.originLon = minLon;

        double widthMeters = (maxLon - minLon) * METERS_PER_DEGREE_LON;
        double heightMeters = (maxLat - minLat) * METERS_PER_DEGREE_LAT;

        this.cols = (int) Math.ceil(widthMeters / cellSize);
        this.rows = (int) Math.ceil(heightMeters / cellSize);

        this.grid = new int[rows][cols];
    }

    /**
     * Marks a specific geographic coordinate as walkable or blocked.
     * @param lat Latitude of the point.
     * @param lon Longitude of the point.
     * @param isWalkable True if the user can walk here, False if it's an obstacle.
     */
    public void setWalkable(double lat, double lon, boolean isWalkable) {
        int[] indices = getIndices(lat, lon);
        if (isValid(indices[0], indices[1])) {
            grid[indices[0]][indices[1]] = isWalkable ? 1 : 0;
        }
    }

    public boolean isWalkable(int row, int col) {
        return isValid(row, col) && grid[row][col] == 1;
    }

    /**
     * Converts Lat/Lon to grid indices (row, col).
     */
    public int[] getIndices(double lat, double lon) {
        int row = (int) ((lat - originLat) * METERS_PER_DEGREE_LAT / cellSize);
        int col = (int) ((lon - originLon) * METERS_PER_DEGREE_LON / cellSize);
        return new int[]{row, col};
    }

    /**
     * Converts grid indices back to Lat/Lon (center of the cell).
     */
    public LatLong getLatLong(int row, int col) {
        double lat = originLat + (row * cellSize + cellSize / 2.0) / METERS_PER_DEGREE_LAT;
        double lon = originLon + (col * cellSize + cellSize / 2.0) / METERS_PER_DEGREE_LON;
        return new LatLong(lat, lon);
    }

    private boolean isValid(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }
}
