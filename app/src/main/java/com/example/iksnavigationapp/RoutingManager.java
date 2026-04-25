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

    /**
     * Initializes the engine using direct PBF import.
     */
    public void initializeOfflineEngine(ProgressListener listener,
                                        Runnable onReady,
                                        Runnable onError) {
        new Thread(() -> {
            try {
                Log.d(TAG, "Initializing GraphHopper 3.0...");

                // 1. Path Configuration
                File baseDir = context.getFilesDir();
                File pbfFile = new File(baseDir, "routing_data.pbf");
                File graphFolder = new File(baseDir, "graph");

                // Persistent Check: Verify if the graph is already imported and has content
                boolean graphExists = graphFolder.exists() && 
                                     graphFolder.isDirectory() && 
                                     graphFolder.list() != null && 
                                     graphFolder.list().length > 0;

                // Load Logic: If the folder exists, we skip the deletion and PBF copying
                if (!graphExists) {
                    Log.d(TAG, "Graph cache missing or corrupted. Starting fresh import...");
                    if (listener != null) listener.onProgress(10, "PREPARING_IMPORT");

                    // Conditional Deletion: ONLY if it exists but is partial/corrupted
                    if (graphFolder.exists()) {
                        Log.d(TAG, "Deleting partial/corrupted graph folder...");
                        deleteDirectory(graphFolder);
                    }

                    // Path Alignment: Ensure PBF is available for the import process
                    if (!pbfFile.exists()) {
                        Log.d(TAG, "Copying PBF from assets (524MB - please wait)...");
                        if (listener != null) listener.onProgress(15, "COPYING_PBF");
                        copyAssetToFile("routing_data.pbf", pbfFile);
                    }
                } else {
                    Log.d(TAG, "Valid graph cache found. Fast-loading engine...");
                    if (listener != null) listener.onProgress(10, "VALIDATING_CACHE");
                }

                // 2. Configuration Setup for GH 3.0
                GraphHopperConfig config = new GraphHopperConfig();
                config.putObject("datareader.file", pbfFile.getAbsolutePath());
                config.putObject("graph.location", graphFolder.getAbsolutePath());
                
                // Memory management and mobile optimizations
                config.putObject("graph.dataaccess", "MMAP");
                config.putObject("import.osm.ignored_highways", "");

                // 3. Profile Setup: 'foot' with fastest weighting
                Profile footProfile = new Profile("foot")
                        .setVehicle("foot")
                        .setWeighting("fastest");

                config.setProfiles(Collections.singletonList(footProfile));

                // 4. Disable Preparation (CH/LM) for faster initial import
                config.putObject("profiles_ch", Collections.emptyList());
                config.putObject("profiles_lm", Collections.emptyList());

                // 5. Engine Creation and Execution
                hopper = new GraphHopper();
                hopper.init(config);
                
                if (listener != null) listener.onProgress(30, graphExists ? "LOADING_ENGINE" : "IMPORT_STARTING");
                
                Log.d(TAG, graphExists ? "LOADING FROM CACHE - V3.0" : "IMPORT STARTED - V3.0");
                
                // Load Logic: Calls import only if needed, otherwise loads from folder
                hopper.importOrLoad();

                isReady = true;
                Log.d(TAG, "SYSTEM_READY: " + (graphExists ? "Loaded" : "Imported") + " successfully.");

                if (listener != null) listener.onProgress(100, "READY");
                if (onReady != null) onReady.run();

            } catch (Exception e) {
                Log.e(TAG, "ENGINE LOAD FAILED: " + e.getMessage(), e);
                if (onError != null) onError.run();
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
