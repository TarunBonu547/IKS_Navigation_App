package com.example.iksnavigationapp;

import android.content.Context;
import android.util.Log;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.GraphHopperConfig;
import com.graphhopper.ResponsePath;
import com.graphhopper.config.Profile;
import com.graphhopper.util.PointList;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Locale;

/**
 * RoutingManager for GraphHopper 3.0.
 * Stabilized for Android to avoid Janino/Runtime compilation issues.
 */
public class RoutingManager {
    private static final String TAG = "RoutingManager";
    private GraphHopper hopper;
    private final Context context;
    private boolean isReady = false;

    public interface ProgressListener {
        void onProgress(int progress, String stage);
    }

    public RoutingManager(Context context) {
        this.context = context;
    }

    private void deleteDirectory(File file) {
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                for (File child : files) {
                    deleteDirectory(child);
                }
            }
        }
        file.delete();
    }

    private void copyAssetToFile(String assetName, File outFile) throws IOException {
        try (InputStream in = context.getAssets().open(assetName);
             OutputStream out = new FileOutputStream(outFile)) {
            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }

    private boolean hasCompleteGraphCache(File graphFolder) {
        if (graphFolder == null || !graphFolder.isDirectory()) return false;
        String[] requiredFiles = {"properties", "nodes", "edges", "geometry", "location_index"};
        for (String name : requiredFiles) {
            File file = new File(graphFolder, name);
            if (!file.isFile() || file.length() == 0) {
                Log.w(TAG, "Graph cache incomplete: missing " + name);
                return false;
            }
        }
        return true;
    }

    /**
     * Initializes the engine using direct PBF import.
     */
    public void initializeOfflineEngine(ProgressListener listener,
                                        Runnable onReady,
                                        Runnable onError) {
        new Thread(() -> {
            boolean retried = false;
            boolean loadingExistingCache = false;
            File graphFolder = null;

            while (true) {
                try {
                    isReady = false;
                    Log.d(TAG, "Initializing GraphHopper...");

                    // Use external files dir where the PBF is stored (matches adb copy location)
                    File baseDir = context.getExternalFilesDir(null);
                    if (baseDir == null) {
                        throw new IllegalStateException("External files directory is unavailable");
                    }
                    File pbfFile = new File(baseDir, "routing_data_city_core.osm.pbf");
                    if (!pbfFile.isFile()) {
                        pbfFile = new File(baseDir, "routing_data.pbf");
                    }
                    graphFolder = new File(baseDir, "graph_hyderabad_v2");

                    // Validate PBF exists before any cache or import logic
                    if (!pbfFile.exists()) {
                        throw new FileNotFoundException(
                                "Routing PBF not found at " + pbfFile.getAbsolutePath() +
                                ". Copy the PBF file to " + baseDir.getAbsolutePath());
                    }
                    Log.d(TAG, "Using routing PBF: " + pbfFile.getAbsolutePath()
                            + " (" + pbfFile.length() + " bytes)");

                    // Check if graph cache exists (only checks folder has files, not validity)
                    boolean graphExists = hasCompleteGraphCache(graphFolder);
                    loadingExistingCache = graphExists;

                    if (!graphExists) {
                        Log.d(TAG, "Graph cache missing. Starting fresh import...");
                        if (listener != null) listener.onProgress(10, "PREPARING_IMPORT");
                        if (graphFolder.exists()) {
                            deleteDirectory(graphFolder);
                        }
                    } else {
                        Log.d(TAG, "Graph cache found. Attempting cache load...");
                        if (listener != null) listener.onProgress(10, "VALIDATING_CACHE");
                    }

                    GraphHopperConfig config = new GraphHopperConfig();
                    config.putObject("datareader.file", pbfFile.getAbsolutePath());
                    config.putObject("graph.location", graphFolder.getAbsolutePath());

                    config.putObject("graph.dataaccess", "MMAP");
                    config.putObject("import.osm.ignored_highways", "");

                    Profile footProfile = new Profile("foot")
                            .setVehicle("foot")
                            .setWeighting("fastest");
                    config.setProfiles(Collections.singletonList(footProfile));
                    config.putObject("profiles_ch", Collections.emptyList());
                    config.putObject("profiles_lm", Collections.emptyList());

                    hopper = new GraphHopper();
                    hopper.init(config);

                    if (graphExists) {
                        if (listener != null) listener.onProgress(30, "LOADING_ENGINE");
                        Log.d(TAG, "LOADING FROM CACHE");
                    } else {
                        if (listener != null) listener.onProgress(30, "IMPORT_STARTING");
                        Log.d(TAG, "IMPORT STARTED");
                    }

                    hopper.importOrLoad();

                    isReady = true;
                    Log.d(TAG, "SYSTEM_READY: " + (graphExists ? "Loaded from cache" : "Imported") + " successfully.");

                    if (listener != null) listener.onProgress(100, "READY");
                    if (onReady != null) onReady.run();
                    return;

                } catch (Exception e) {
                    isReady = false;

                    // Recovery: if cache load failed and we haven't retried yet,
                    // delete the corrupt graph folder and retry once with fresh import
                    if (!retried && loadingExistingCache && graphFolder != null && graphFolder.exists()) {
                        retried = true;
                        Log.w(TAG, "Cached graph load failed (" + e.getMessage()
                                + "). Clearing corrupt cache and retrying once...");
                        try {
                            deleteDirectory(graphFolder);
                        } catch (Exception delEx) {
                            Log.e(TAG, "Failed to delete corrupt graph folder", delEx);
                        }
                        continue;
                    }

                    Log.e(TAG, "ENGINE LOAD FAILED: " + e.getMessage(), e);
                    if (onError != null) onError.run();
                    return;
                }
            }
        }).start();
    }

    public GHResponse calculateAuspiciousRoute(double fromLat, double fromLon,
                                               double toLat, double toLon) {
        if (hopper == null || !isReady) {
            Log.e(TAG, "Engine not ready");
            return null;
        }

        try {
            GHRequest req = new GHRequest(fromLat, fromLon, toLat, toLon)
                    .setProfile("foot")
                    .setLocale(Locale.US);

            return hopper.route(req);
        } catch (Exception e) {
            Log.e(TAG, "Routing error", e);
            return null;
        }
    }

    public GHResponse calculateAlternatives(double fromLat, double fromLon, double toLat, double toLon) {
        if (hopper == null || !isReady) return null;
        try {
            GHRequest req = new GHRequest(fromLat, fromLon, toLat, toLon)
                    .setProfile("foot")
                    .setAlgorithm("alternative_route")
                    .setLocale(Locale.US);
            req.getHints().putObject("alternative_route.max_paths", 3);
            req.getHints().putObject("alternative_route.max_weight_factor", 1.5);
            req.getHints().putObject("alternative_route.max_share_factor", 0.6);
            return hopper.route(req);
        } catch (Exception e) {
            Log.e(TAG, "Alternative routing error", e);
            return null;
        }
    }

    public static PointList extractFullPointList(GHResponse response) {
        if (response == null || response.hasErrors()) return PointList.EMPTY;
        ResponsePath best = response.getBest();
        return best.getPoints();
    }

    public boolean isReady() {
        return isReady;
    }

    public void close() {
        if (hopper != null) {
            hopper.close();
            hopper = null;
        }
        isReady = false;
    }
}
