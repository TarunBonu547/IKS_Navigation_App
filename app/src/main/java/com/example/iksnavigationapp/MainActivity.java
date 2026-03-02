package com.example.iksnavigationapp;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.MapController;

/**
 * MainActivity handles the primary user interface and logic for the navigation app.
 * It coordinates UI components, manages the graph data, and executes pathfinding.
 */
public class MainActivity extends AppCompatActivity {

    private Spinner startSpinner, endSpinner;
    private TextView outputText;
    private Button computeButton;
    private FrameLayout mapContainer;

    private MapView osmMap;

    private final ArrayList<Landmark> landmarks = new ArrayList<>();
    private final ArrayList<ArrayList<Edge>> graph = new ArrayList<>();

    private final ArrayList<String> blockedEdges = new ArrayList<>();

    /**
     * PathResult is a simple data structure to store the computed path and its total cost.
     * It holds a list of landmark indices and a double representing the total distance.
     */
    static class PathResult {
        ArrayList<Integer> path;
        double totalCost;

        PathResult(ArrayList<Integer> path, double totalCost) {
            this.path = path;
            this.totalCost = totalCost;
        }
    }

    /**
     * onCreate initializes the activity, setting up the layout and calling helper methods for setup.
     * It ensures the UI, graph, and interactive elements are ready when the activity starts.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // Initialize OSM Configuration
        Configuration.getInstance().setUserAgentValue(getPackageName());

        // Initialize OSM Map
        osmMap = findViewById(R.id.osmMap);
        osmMap.setTileSource(TileSourceFactory.MAPNIK);
        osmMap.setMultiTouchControls(true);

        // Set Fixed Location (Hyderabad Example)
        GeoPoint fixedLocation = new GeoPoint(17.3850, 78.4867);

        MapController controller = (MapController) osmMap.getController();
        controller.setZoom(15.0);
        controller.setCenter(fixedLocation);


        initializeUI();
        initializeGraph();
        setupSpinners();
        setupListeners();
    }

    /**
     * initializeUI links the Java objects to their corresponding views in the XML layout.
     * It finds and assigns spinners, text views, buttons, and the map container.
     */
    private void initializeUI() {
        startSpinner = findViewById(R.id.startSpinner);
        endSpinner = findViewById(R.id.endSpinner);
        outputText = findViewById(R.id.outputText);
        computeButton = findViewById(R.id.computeButton);
        mapContainer = findViewById(R.id.mapContainer);
    }

    /**
     * setupSpinners populates the start and destination dropdown menus with landmark names.
     * It uses an ArrayAdapter to link the landmark list to the UI spinner components.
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
     * setupListeners defines the behavior for interactive UI elements, like the compute button.
     * It triggers path calculation and map updates when the user clicks the button.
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
     * isEdgeBlocked checks if a road between two specific landmarks is currently impassable.
     * It verifies the connection against a list of blocked edges in both directions.
     */
    private boolean isEdgeBlocked(int u, int v) {

        String edge1 = u + "-" + v;
        String edge2 = v + "-" + u;

        return blockedEdges.contains(edge1) || blockedEdges.contains(edge2);
    }

    /**
     * initializeGraph sets up the initial map data, including landmark coordinates and roads.
     * It defines the network structure and can also specify initially blocked paths.
     */
    private void initializeGraph() {

        landmarks.clear();
        graph.clear();
        blockedEdges.clear();

        landmarks.add(new Landmark("Cyber Towers", 500, 200));      // 0
        landmarks.add(new Landmark("Shilparamam", 750, 300));       // 1
        landmarks.add(new Landmark("Inorbit Mall", 250, 450));      // 2
        landmarks.add(new Landmark("Mindspace", 1000, 450));         // 3
        landmarks.add(new Landmark("Durgam Cheruvu", 800, 700));    // 4

        for (int i = 0; i < landmarks.size(); i++) {
            graph.add(new ArrayList<>());
        }

        addEdge(0, 1, 1.2);
        addEdge(0, 2, 2.4);
        addEdge(1, 3, 3.6);
        addEdge(2, 4, 3.1);
        addEdge(3, 4, 1.8);
        addEdge(1, 4, 2.5);

        blockedEdges.add("0-1");
    }

    /**
     * addEdge creates a bidirectional road connection between two landmarks with a given distance.
     * It adds an Edge object to the adjacency list of both landmark indices.
     */
    private void addEdge(int from, int to, double distance) {
        graph.get(from).add(new Edge(to, distance));
        graph.get(to).add(new Edge(from, distance));
    }

    /**
     * runDijkstra calculates the shortest available path between two landmarks using Dijkstra's algorithm.
     * It considers road distances and avoids any roads that are currently marked as blocked.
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

                if (isEdgeBlocked(u, v)) continue;

                if (!visited[v] && dist[u] + weight < dist[v]) {
                    dist[v] = dist[u] + weight;
                    parent[v] = u;
                }
            }
        }

        ArrayList<Integer> path = new ArrayList<>();
        int current = destination;

        if (dist[destination] == Double.MAX_VALUE) {
            return new PathResult(new ArrayList<>(), 0);
        }

        while (current != -1) {
            path.add(0, current);
            current = parent[current];
        }

        return new PathResult(path, dist[destination]);
    }

    /**
     * drawPath updates the map display by creating a new IKSMapView with the current path data.
     * It replaces any existing map view in the container with the newly rendered one.
     */
    private void drawPath(ArrayList<Integer> path) {

        IKSMapView mapView = new IKSMapView(
                this,
                landmarks,
                graph,
                path,
                blockedEdges
        );

        mapContainer.removeAllViews();
        mapContainer.addView(mapView);
    }

    /**
     * displayPathInfo formats and displays the text results of the navigation, showing landmarks and distance.
     * It provides feedback to the user if no path is available due to road blocks.
     */
    private void displayPathInfo(PathResult result) {

        if (result.path.isEmpty()) {
            outputText.setText("No Path Available (Road Blocked).");
            return;
        }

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

    @Override
    protected void onResume() {
        super.onResume();
        if (osmMap != null) {
            osmMap.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (osmMap != null) {
            osmMap.onPause();
        }
    }
}