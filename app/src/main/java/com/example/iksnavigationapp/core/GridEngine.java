package com.example.iksnavigationapp.core;

public class GridEngine {
    private char[][] grid = {
            {'S','.','.','.'},
            {'.','.','#','.'},
            {'.','.','.','D'}
    };

    private int currRow = 0;
    private int currCol = 0;

    public String navigate(String primaryDir){

        StringBuilder steps = new StringBuilder();

        int moveCount = 0;

        while(!(currRow == 2 && currCol == 3) && moveCount <= 50) {

            boolean moved = false;

            moved = move(primaryDir, steps);

            if (!moved) {
                if (!primaryDir.equals("South")) {
                    moved = move("South", steps);
                }

                if (!primaryDir.equals("North") && !moved) {
                    moved = move("North", steps);
                }

                if (!primaryDir.equals("East") && !moved) {
                    moved = move("East", steps);
                }

                if (!primaryDir.equals("West") && !moved) {
                    moved = move("West", steps);
                }
            }

            if (!moved) {
                steps.append("No possible moves .Stuck\n");
                break;
            }
            moveCount++;
        }

        if(moveCount >= 50){
            steps.append("Movement limit reached. Stopping.\n");
        }

        if(currRow == 2 && currCol == 3){
            steps.append("Destination Reached!!\n");
        }

        return steps.toString();
    }

    private boolean move(String direct, StringBuilder steps){
        int newRow = currRow;
        int newCol = currCol;

        switch (direct){

            case "East":
                newCol++;
                break;

            case "South":
                newRow++;
                break;

            case "North":
                newRow--;
                break;

            case "West":
                newCol--;
                break;


        }

        if(isValid(newRow,newCol)){
            currCol = newCol;
            currRow = newRow;
            if (grid[currRow][currCol] != 'D') {
                grid[currRow][currCol] = '*';
            }
            steps.append("Move ").append(direct).append("\n");
            return true;
        }

        return false;
    }

    private boolean isValid(int row,int col){

        if(row < 0 || col < 0 || row >= grid.length || col >= grid[0].length ){
            return  false;
        }

        return grid[row][col] != '#' && grid[row][col] != '*';
    }

    public String getFormattedGrid(){
        StringBuilder builder = new StringBuilder();

        for(char [] row : grid){
            for(char cell : row){
                builder.append(cell).append(" ");
            }
            builder.append("\n");
        }

        return builder.toString();
    }
}
