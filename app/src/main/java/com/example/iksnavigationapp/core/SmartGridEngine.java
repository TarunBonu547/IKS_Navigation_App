package com.example.iksnavigationapp.core;

import java.util.PriorityQueue;
import java.util.ArrayList;
import java.util.List;

/**
 * SmartGridEngine handles navigation within a custom grid, using weighted directions.
 * It employs Dijkstra's algorithm to determine the most efficient route.
 */
public class SmartGridEngine {

    /**
     * Node represents a cell in the grid with a cost associated with reaching it.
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
     * Executes the pathfinding logic on the grid based on a preferred celestial direction.
     * @param celestialDirection The preferred direction, which influences movement costs.
     * @return A string containing the grid visualization and navigation instructions.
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
     * Defines possible moves from a cell and their respective costs based on the preferred direction.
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
     * Validates if a specific row and column index is within the grid bounds and is not an obstacle.
     */
    private boolean isValid(int row, int col) {

        return row >= 0 &&
                col >= 0 &&
                row < rows &&
                col < cols &&
                originalGrid[row][col] != '#';
    }

    /**
     * Traces back from the destination to the source to build the path list and visual grid.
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
     * Converts the list of path coordinates into human-readable movement steps.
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
     * Formats the 2D grid array into a multi-line string for text output.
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
