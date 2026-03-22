package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.MapController;

import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

/**
 * MainActivity is the primary entry point of the application.
 * It manages the map display using osmdroid and handles user interactions for pathfinding.
 */
public class MainActivity extends AppCompatActivity {


    private ArrayList<GeoPoint> savedRoutePoints = new ArrayList<>();

    private TextView routeETA;
    private View bottomCard;
    private TextView routeDistance;

    private View card;
    private ImageView fab;

    private Spinner startSpinner, endSpinner;
    private TextView outputText;
    private Button computeButton;

    private MapView osmMap;

    private final ArrayList<Landmark> landmarks = new ArrayList<>();
    private final ArrayList<ArrayList<Edge>> graph = new ArrayList<>();

    private final ArrayList<String> blockedEdges = new ArrayList<>();


    /**
     * PathResult holds the calculated path as a list of landmark indices and the total travel cost.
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
     * Called when the activity is first created. Initializes configurations, UI elements, and data structures.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                getApplicationContext(),
                getSharedPreferences("osmdroid", MODE_PRIVATE)
        );

        Configuration.getInstance().setUserAgentValue(getPackageName());

        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        getWindow().setStatusBarColor(getResources().getColor(R.color.black));


        setContentView(R.layout.activity_main);

        card = findViewById(R.id.topCard);
        fab = findViewById(R.id.floatingBtn);

        bottomCard = findViewById(R.id.bottomCard);
        routeDistance = findViewById(R.id.routeDistance);

        routeETA = findViewById(R.id.routeETA);

        fab.setOnClickListener(v -> {
            card.setTranslationY(-card.getHeight());
            card.setAlpha(0f);
            card.setVisibility(View.VISIBLE);

            card.animate()
                    .translationY(0)
                    .alpha(1f)
                    .setDuration(300);

            fab.animate()
                    .scaleX(0f)
                    .scaleY(0f)
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction(() -> fab.setVisibility(View.GONE));

            bottomCard.animate()
                    .translationY(300f)
                    .setDuration(200)
                    .withEndAction(() -> bottomCard.setVisibility(View.GONE));

            fab.bringToFront();


        });

        Configuration.getInstance().setUserAgentValue(getPackageName());

        osmMap = findViewById(R.id.osmMap);
        osmMap.setTileSource(TileSourceFactory.MAPNIK);
        osmMap.setMultiTouchControls(true);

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
     * Links Java objects to their respective view components in the layout XML.
     */
    private void initializeUI() {
        startSpinner = findViewById(R.id.startSpinner);
        endSpinner = findViewById(R.id.endSpinner);
        outputText = findViewById(R.id.outputText);
        computeButton = findViewById(R.id.computeButton);
    }

    /**
     * Loads pre-defined route coordinate data from a JSON asset file based on start and end points.
     */
    public ArrayList<GeoPoint> loadRouteFromJSON(int start, int end) {

        ArrayList<GeoPoint> points = new ArrayList<>();

        try {
            String fileName = "route_" + start + "_" + end + ".json";

            InputStream is = getAssets().open(fileName);

            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();

            String json = new String(buffer, "UTF-8");

            org.json.JSONArray array = new org.json.JSONArray(json);

            for (int i = 0; i < array.length(); i++) {
                org.json.JSONArray coord = array.getJSONArray(i);

                double lat = coord.getDouble(0);
                double lon = coord.getDouble(1);

                points.add(new GeoPoint(lat, lon));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return points;
    }

    /**
     * Configures the Spinners used for selecting start and destination landmarks.
     */
    private void setupSpinners() {

        ArrayList<String> landmarkNames = new ArrayList<>();

        for (Landmark lm : landmarks) {
            landmarkNames.add(lm.name);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                R.layout.spinner_selected_item,
                landmarkNames
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView text = (TextView) view;
                text.setTextColor(android.graphics.Color.BLACK); 
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView text = (TextView) view;
                text.setTextColor(android.graphics.Color.BLACK);
                return view;
            }
        };

        adapter.setDropDownViewResource(R.layout.spinner_item);

        startSpinner.setAdapter(adapter);
        endSpinner.setAdapter(adapter);

        startSpinner.setSelection(0);
        endSpinner.setSelection(1);
    }

    /**
     * Assigns click listeners to UI buttons to trigger pathfinding and route display logic.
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

            Landmark startLm = landmarks.get(startIndex);
            Landmark endLm = landmarks.get(endIndex);

            GeoPoint start = new GeoPoint(startLm.x, startLm.y);
            GeoPoint end = new GeoPoint(endLm.x, endLm.y);

            ArrayList<GeoPoint> route = loadRouteFromJSON(startIndex, endIndex);

            if (route == null || route.isEmpty()) {
                outputText.setText("Route not available");
                return;
            }

            drawSavedRoute(route);

            displayPathInfo(result);

            card.animate()
                    .translationY(-card.getHeight())
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> card.setVisibility(View.GONE));

            fab.setScaleX(0f);
            fab.setScaleY(0f);
            fab.setAlpha(0f);
            fab.setVisibility(View.VISIBLE);

            fab.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(300);

            routeDistance.setText("Distance: " + String.format("%.2f km", result.totalCost));

            double distance = result.totalCost;
            double speed = 40.0;

            double timeHours = distance / speed;
            int timeMinutes = (int) Math.round(timeHours * 60);

            routeETA.setText("ETA: " + timeMinutes + " min");

            bottomCard.setTranslationY(300f);
            bottomCard.setVisibility(View.VISIBLE);

            bottomCard.animate()
                    .translationY(0)
                    .setDuration(300);

            routeDistance.setText("Distance: " + String.format("%.2f km", result.totalCost));


        });
    }

    /**
     * Checks if a direct path between two landmark indices is currently marked as blocked.
     */
    private boolean isEdgeBlocked(int u, int v) {

        String edge1 = u + "-" + v;
        String edge2 = v + "-" + u;

        return blockedEdges.contains(edge1) || blockedEdges.contains(edge2);
    }

    /**
     * Initializes the landmarks and road network graph for pathfinding.
     */
    private void initializeGraph() {

        landmarks.clear();
        graph.clear();
        blockedEdges.clear();

        landmarks.add(new Landmark("Cyber Towers", 17.4504, 78.3816));   
        landmarks.add(new Landmark("Shilparamam", 17.4526, 78.3783));   
        landmarks.add(new Landmark("Inorbit Mall", 17.4340, 78.3866));  

        for (int i = 0; i < landmarks.size(); i++) {
            graph.add(new ArrayList<>());
        }

        addEdge(0, 1, 1.2); 
        addEdge(1, 2, 2.0); 
        addEdge(0, 2, 2.8); 

        blockedEdges.add("0-1");
    }

    /**
     * Adds a bidirectional weighted edge between two landmarks in the graph adjacency list.
     */
    private void addEdge(int from, int to, double distance) {
        graph.get(from).add(new Edge(to, distance));
        graph.get(to).add(new Edge(from, distance));
    }

    /**
     * Executes Dijkstra's algorithm to find the shortest path between the source and destination landmarks.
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
     * Clears existing overlays and draws markers and a polyline connecting landmarks in the provided path.
     */
    private void drawPath(ArrayList<Integer> path) {

        if (path.isEmpty()) return;

        osmMap.getOverlays().clear();

        ArrayList<GeoPoint> geoPoints = new ArrayList<>();

        for (int i = 0; i < path.size(); i++) {
            int index = path.get(i);
            Landmark lm = landmarks.get(index);

            GeoPoint point = new GeoPoint(lm.x, lm.y);
            geoPoints.add(point);

            Marker marker = new Marker(osmMap);
            marker.setPosition(point);
            marker.setTitle(lm.name);

            marker.setIcon(getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default));

            if (i == 0) {
                marker.getIcon().setTint(android.graphics.Color.GREEN); 
            } else if (i == path.size() - 1) {
                marker.getIcon().setTint(android.graphics.Color.RED); 
            } else {
                marker.getIcon().setTint(android.graphics.Color.BLUE); 
            }

            osmMap.getOverlays().add(marker);
        }


        Polyline line = new Polyline();
        line.setPoints(geoPoints);
        line.setWidth(10f);
        line.setColor(android.graphics.Color.BLUE);

        osmMap.getOverlays().add(line);

        osmMap.getController().setCenter(geoPoints.get(0));


        osmMap.invalidate();
    }

    /**
     * Formats and displays textual navigation results, such as the sequence of landmarks and total distance.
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

    /**
     * Resumes the map view when the activity comes to the foreground.
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (osmMap != null) {
            osmMap.onResume();
        }
    }

    /**
     * Pauses the map view when the activity goes into the background to save resources.
     */
    @Override
    protected void onPause() {
        super.onPause();
        if (osmMap != null) {
            osmMap.onPause();
        }
    }

    /**
     * Asynchronously fetches route data from an OSRM server for the given start and end points.
     */
    private void fetchRoute(GeoPoint start, GeoPoint end) {

        new Thread(() -> {
            try {
                String urlString = "https://router.project-osrm.org/route/v1/driving/"
                        + start.getLongitude() + "," + start.getLatitude() + ";"
                        + end.getLongitude() + "," + end.getLatitude()
                        + "?overview=full&geometries=geojson";

                java.net.URL url = new java.net.URL(urlString);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(conn.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                parseAndDrawRoute(response.toString());

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Parses a GeoJSON route response and updates the map UI with the polyline and markers on the main thread.
     */
    private void parseAndDrawRoute(String json) {

        try {
            org.json.JSONObject obj = new org.json.JSONObject(json);
            org.json.JSONArray routes = obj.getJSONArray("routes");

            if (routes.length() == 0) return;

            org.json.JSONObject route = routes.getJSONObject(0);
            org.json.JSONObject geometry = route.getJSONObject("geometry");
            org.json.JSONArray coordinates = geometry.getJSONArray("coordinates");

            ArrayList<GeoPoint> routePoints = new ArrayList<>();

            for (int i = 0; i < coordinates.length(); i++) {
                org.json.JSONArray coord = coordinates.getJSONArray(i);

                double lon = coord.getDouble(0);
                double lat = coord.getDouble(1);

                routePoints.add(new GeoPoint(lat, lon));
            }

            for (GeoPoint p : routePoints) {
                android.util.Log.d("ROUTE", p.getLatitude() + ", " + p.getLongitude());
            }

            savedRoutePoints = routePoints;

            runOnUiThread(() -> {

                osmMap.getOverlays().clear();

                Polyline line = new Polyline();
                line.setPoints(routePoints);
                line.setWidth(10f);
                line.setColor(android.graphics.Color.BLUE);
                osmMap.getOverlays().add(line);

                if (routePoints.size() > 0) {
                    Marker startMarker = new Marker(osmMap);
                    startMarker.setPosition(routePoints.get(0));
                    startMarker.setTitle("Start");
                    startMarker.setIcon(getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default));
                    startMarker.getIcon().setTint(android.graphics.Color.GREEN);
                    osmMap.getOverlays().add(startMarker);

                    Marker endMarker = new Marker(osmMap);
                    endMarker.setPosition(routePoints.get(routePoints.size() - 1));
                    endMarker.setTitle("End");
                    endMarker.setIcon(getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default));
                    endMarker.getIcon().setTint(android.graphics.Color.RED);
                    osmMap.getOverlays().add(endMarker);

                    osmMap.getController().setCenter(routePoints.get(0));
                    osmMap.getController().setZoom(15.0);
                }

                osmMap.invalidate();
            });

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    /**
     * Draws a list of route points on the map and zooms to fit the entire route bounding box.
     */
    public void drawSavedRoute(List<GeoPoint> routePoints) {

        if (routePoints == null || routePoints.isEmpty()) return;

        osmMap.getOverlays().clear();

        Polyline line = new Polyline();
        line.setPoints(routePoints);
        line.setWidth(10f);
        line.setColor(android.graphics.Color.BLUE);
        osmMap.getOverlays().add(line);

        Marker startMarker = new Marker(osmMap);
        startMarker.setPosition(routePoints.get(0));
        startMarker.setTitle("Start");
        startMarker.setIcon(getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default));
        startMarker.getIcon().setTint(android.graphics.Color.GREEN);
        osmMap.getOverlays().add(startMarker);

        Marker endMarker = new Marker(osmMap);
        endMarker.setPosition(routePoints.get(routePoints.size() - 1));
        endMarker.setTitle("End");
        endMarker.setIcon(getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default));
        endMarker.getIcon().setTint(android.graphics.Color.RED);
        osmMap.getOverlays().add(endMarker);


        MapController controller = (MapController) osmMap.getController();

        controller.setZoom(13.0);

        org.osmdroid.util.BoundingBox boundingBox =
                org.osmdroid.util.BoundingBox.fromGeoPoints(routePoints);

        GeoPoint center = boundingBox.getCenterWithDateLine();
        controller.animateTo(center);

        new android.os.Handler().postDelayed(() -> {
            osmMap.zoomToBoundingBox(boundingBox, true);
        }, 600);

        osmMap.invalidate();
    }

    /**
     * Returns a static list of points representing a default offline route for testing.
     */
    public List<GeoPoint> getOfflineRoute() {
        List<GeoPoint> points = new ArrayList<>();

        points.add(new GeoPoint(17.4504, 78.3816));
        points.add(new GeoPoint(17.4510, 78.3821));
        points.add(new GeoPoint(17.4518, 78.3830));
        points.add(new GeoPoint(17.4526, 78.3783));

        return points;
    }
}