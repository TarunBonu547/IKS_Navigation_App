package com.example.iksnavigationapp;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

/**
 * The main activity for the IKS Navigation App, handling user interaction and displaying the map.
 */
public class MainActivity extends AppCompatActivity {

    private Spinner startSpinner, endSpinner;
    private TextView outputText;
    private Button computeButton;
    private FrameLayout mapContainer;

    private final ArrayList<Landmark> landmarks = new ArrayList<>();
    private final ArrayList<ArrayList<Edge>> graph = new ArrayList<>();

    /**
     * Represents the result of a pathfinding calculation, including the path and its total cost.
     */
    static class PathResult {
        ArrayList<Integer> path;
        double totalCost;

        /**
         * Constructs a PathResult with the given path and total cost.
         */
        PathResult(ArrayList<Integer> path, double totalCost) {
            this.path = path;
            this.totalCost = totalCost;
        }
    }

    /**
     * Initializes the activity, sets up the UI, graph, spinners, and listeners.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeUI();
        initializeGraph();
        setupSpinners();
        setupListeners();
    }

    /**
     * Initializes the UI components.
     */
    private void initializeUI() {
        startSpinner = findViewById(R.id.startSpinner);
        endSpinner = findViewById(R.id.endSpinner);
        outputText = findViewById(R.id.outputText);
        computeButton = findViewById(R.id.computeButton);
        mapContainer = findViewById(R.id.mapContainer);
    }

    /**
     * Sets up the spinners with landmark data.
     */
    private void setupSpinners() {

        ArrayList<String> landmarkNames = new ArrayList<>();

        for (Landmark lm : landmarks) {
            landmarkNames.add(lm.name);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                landmarkNames
        );

        startSpinner.setAdapter(adapter);
        endSpinner.setAdapter(adapter);
    }

    /**
     * Sets up the listener for the compute button.
     */
    private void setupListeners() {

        computeButton.setOnClickListener(v -> {

            int startIndex = startSpinner.getSelectedItemPosition();
            int endIndex = endSpinner.getSelectedItemPosition();

            if (startIndex == endIndex) {
                outputText.setText("Start and Destination cannot be the same.");
                return;
            }

            PathResult result = runDijkstra(startIndex, endIndex);

            drawPath(result.path);
            displayPathInfo(result);
        });
    }

    /**
     * Initializes the graph with landmark and edge data.
     */
    private void initializeGraph() {

        landmarks.clear();
        graph.clear();

        landmarks.add(new Landmark("Cyber Towers", 500, 200));
        landmarks.add(new Landmark("Shilparamam", 750, 300));
        landmarks.add(new Landmark("Inorbit Mall", 250, 450));
        landmarks.add(new Landmark("Mindspace", 900, 450));
        landmarks.add(new Landmark("Durgam Cheruvu", 800, 700));

        for (int i = 0; i < landmarks.size(); i++) {
            graph.add(new ArrayList<>());
        }

        addEdge(0, 1, 1.2);
        addEdge(0, 2, 2.4);
        addEdge(1, 3, 2.6);
        addEdge(2, 4, 3.1);
        addEdge(3, 4, 1.8);
        addEdge(1, 4, 2.5);
    }

    /**
     * Adds an edge to the graph.
     */
    private void addEdge(int from, int to, double distance) {
        graph.get(from).add(new Edge(to, distance));
        graph.get(to).add(new Edge(from, distance));
    }

    /**
     * Runs Dijkstra's algorithm to find the shortest path between two landmarks.
     */
    private PathResult runDijkstra(int source, int destination) {

        int n = landmarks.size();

        double[] dist = new double[n];
        int[] parent = new int[n];
        boolean[] visited = new boolean[n];

        for (int i = 0; i < n; i++) {
            dist[i] = Double.MAX_VALUE;
            parent[i] = -1;
        }

        dist[source] = 0;

        for (int i = 0; i < n; i++) {

            int u = -1;
            double minDist = Double.MAX_VALUE;

            for (int j = 0; j < n; j++) {
                if (!visited[j] && dist[j] < minDist) {
                    minDist = dist[j];
                    u = j;
                }
            }

            if (u == -1) break;

            visited[u] = true;

            for (Edge edge : graph.get(u)) {

                int v = edge.to;
                double weight = edge.distance;

                if (!visited[v] && dist[u] + weight < dist[v]) {
                    dist[v] = dist[u] + weight;
                    parent[v] = u;
                }
            }
        }

        ArrayList<Integer> path = new ArrayList<>();
        int current = destination;

        while (current != -1) {
            path.add(0, current);
            current = parent[current];
        }

        return new PathResult(path, dist[destination]);
    }

    /**
     * Draws the calculated path on the map.
     */
    private void drawPath(ArrayList<Integer> path) {

        IKSMapView mapView = new IKSMapView(
                this,
                landmarks,
                graph,
                path
        );

        mapContainer.removeAllViews();
        mapContainer.addView(mapView);
    }

    /**
     * Displays information about the calculated path, including the landmarks and total distance.
     */
    private void displayPathInfo(PathResult result) {

        StringBuilder info = new StringBuilder();

        for (int i = 0; i < result.path.size(); i++) {
            info.append(landmarks.get(result.path.get(i)).name);
            if (i != result.path.size() - 1) {
                info.append(" → ");
            }
        }

        info.append("\n\nTotal Distance: ")
                .append(String.format("%.2f km", result.totalCost));

        outputText.setText(info.toString());
    }
}