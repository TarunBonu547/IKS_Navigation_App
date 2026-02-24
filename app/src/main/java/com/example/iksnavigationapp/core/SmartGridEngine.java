package com.example.iksnavigationapp.core;

import java.util.PriorityQueue;
import java.util.ArrayList;
import java.util.List;

/**
 * SmartGridEngine implements a grid-based pathfinding system using celestial directions for weights.
 * It uses Dijkstra's algorithm to navigate a custom grid and provides text-based instructions.
 */
public class SmartGridEngine {

    /**
     * Node represents a single cell in the navigation grid with its coordinates and accumulated cost.
     * It is used by the PriorityQueue to explore the grid efficiently during pathfinding.
     */
    private static class Node {
        int row, col, cost;

        Node(int row, int col, int cost) {
            this.row = row;
            this.col = col;
            this.cost = cost;
        }
    }

    private char[][] originalGrid = {
            {'S', '.', '#', '.', '.'},
            {'.', '.', '.', '.', '.'},
            {'.', '#', '.', '.', '.'},
            {'#', '.', '#', '.', '#'},
            {'.', '.', '.', '.', 'D'}
    };

    private int rows = originalGrid.length;
    private int cols = originalGrid[0].length;

    /**
     * navigate calculates the best path from start to destination based on a preferred celestial direction.
     * It returns a formatted string containing the visual grid path and step-by-step movement instructions.
     */
    public String navigate(String celestialDirection) {

        int[][] dist = new int[rows][cols];
        int[][] parentRow = new int[rows][cols];
        int[][] parentCol = new int[rows][cols];

        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++)
                dist[i][j] = Integer.MAX_VALUE;

        PriorityQueue<Node> pq =
                new PriorityQueue<>((a, b) -> Integer.compare(a.cost, b.cost));

        int startR = 0;
        int startC = 0;
        int destR = 4;
        int destC = 4;

        dist[startR][startC] = 0;
        pq.add(new Node(startR, startC, 0));

        while (!pq.isEmpty()) {

            Node current = pq.poll();

            int row = current.row;
            int col = current.col;

            if (current.cost > dist[row][col])
                continue;

            if (row == destR && col == destC)
                break;

            for (int[] move : getDirectionalMovesWithCost(celestialDirection)) {

                int newRow = row + move[0];
                int newCol = col + move[1];
                int moveCost = move[2];

                if (isValid(newRow, newCol)) {

                    int newDist = dist[row][col] + moveCost;

                    if (newDist < dist[newRow][newCol]) {

                        dist[newRow][newCol] = newDist;
                        parentRow[newRow][newCol] = row;
                        parentCol[newRow][newCol] = col;

                        pq.add(new Node(newRow, newCol, newDist));
                    }
                }
            }
        }

        if (dist[destR][destC] == Integer.MAX_VALUE)
            return "No Path Found";

        return reconstruct(parentRow, parentCol,
                destR, destC, startR, startC);
    }

    /**
     * getDirectionalMovesWithCost returns possible movements from a cell, weighted by the current celestial direction.
     * Moving in the preferred celestial direction costs less than moving in other directions.
     */
    private int[][] getDirectionalMovesWithCost(String dir) {

        switch (dir) {

            case "East":
                return new int[][]{
                        {0, 1, 1},
                        {-1, 0, 2},
                        {1, 0, 2},
                        {0, -1, 3}
                };

            case "South":
                return new int[][]{
                        {1, 0, 1},
                        {0, 1, 2},
                        {0, -1, 2},
                        {-1, 0, 3}
                };

            case "West":
                return new int[][]{
                        {0, -1, 1},
                        {-1, 0, 2},
                        {1, 0, 2},
                        {0, 1, 3}
                };

            case "North":
                return new int[][]{
                        {-1, 0, 1},
                        {0, 1, 2},
                        {0, -1, 2},
                        {1, 0, 3}
                };
        }

        return new int[0][0];
    }

    /**
     * isValid determines if a target grid cell is within boundaries and is not an obstacle.
     * It ensures the navigation algorithm stays within the grid and avoids '#' characters.
     */
    private boolean isValid(int row, int col) {

        return row >= 0 &&
                col >= 0 &&
                row < rows &&
                col < cols &&
                originalGrid[row][col] != '#';
    }

    /**
     * reconstruct traces back the path from the destination to the start using parent pointers.
     * It also prepares a visual representation of the path on a copy of the original grid.
     */
    private String reconstruct(int[][] parentRow,
                               int[][] parentCol,
                               int destRow,
                               int destCol,
                               int startRow,
                               int startCol) {

        List<int[]> pathList = new ArrayList<>();

        int row = destRow;
        int col = destCol;

        while (!(row == startRow && col == startCol)) {

            pathList.add(0, new int[]{row, col});

            int tempRow = parentRow[row][col];
            int tempCol = parentCol[row][col];

            row = tempRow;
            col = tempCol;
        }

        pathList.add(0, new int[]{startRow, startCol});

        char[][] gridCopy = new char[rows][cols];
        for (int i = 0; i < rows; i++)
            System.arraycopy(originalGrid[i], 0, gridCopy[i], 0, cols);

        for (int[] cell : pathList) {
            int r = cell[0];
            int c = cell[1];
            if (gridCopy[r][c] != 'S' && gridCopy[r][c] != 'D')
                gridCopy[r][c] = '*';
        }

        return "IKS-Oriented Weighted Navigation Grid:\n"
                + getFormattedGrid(gridCopy)
                + "\nNavigation Instructions:\n"
                + generateInstructions(pathList);
    }

    /**
     * generateInstructions converts the list of grid coordinates into human-readable movement directions.
     * It compares adjacent nodes in the path to determine if the move is North, South, East, or West.
     */
    private String generateInstructions(List<int[]> pathList) {

        StringBuilder instructions = new StringBuilder();

        for (int i = 0; i < pathList.size() - 1; i++) {

            int r1 = pathList.get(i)[0];
            int c1 = pathList.get(i)[1];
            int r2 = pathList.get(i + 1)[0];
            int c2 = pathList.get(i + 1)[1];

            if (r2 == r1 && c2 == c1 + 1)
                instructions.append("Move East\n");
            else if (r2 == r1 && c2 == c1 - 1)
                instructions.append("Move West\n");
            else if (r2 == r1 + 1 && c2 == c1)
                instructions.append("Move South\n");
            else if (r2 == r1 - 1 && c2 == c1)
                instructions.append("Move North\n");
        }

        return instructions.toString();
    }

    /**
     * getFormattedGrid creates a multi-line string representation of the navigation grid.
     * It is used to visually present the path and obstacles in the final output text.
     */
    private String getFormattedGrid(char[][] gridToPrint) {

        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                builder.append(gridToPrint[i][j]).append("    ");
            }
            builder.append("\n\n");
        }

        return builder.toString();
    }
}
