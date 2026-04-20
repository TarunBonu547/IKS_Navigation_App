package com.example.iksnavigationapp;

import android.content.Context;
import android.util.Log;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.config.CHProfile;
import com.graphhopper.config.Profile;

import java.io.File;
import java.util.Locale;

public class RoutingManager {
    private static final String TAG = "RoutingManager";
    private GraphHopper hopper;
    private final Context context;

    public RoutingManager(Context context) {
        this.context = context;
    }

    public interface ProgressListener {
        void onProgress(int progress, String stage);
    }

    private class ProgressHopper extends GraphHopper {
        private final ProgressListener listener;

        public ProgressHopper(ProgressListener listener) {
            this.listener = listener;
        }

        @Override
        public boolean load() {
            if (listener != null) listener.onProgress(10, "Checking cache...");
            return super.load();
        }

        @Override
        protected void importOSM() {
            if (listener != null) listener.onProgress(30, "Importing OSM...");
            super.importOSM();
        }

        @Override
        protected void postProcessing(boolean flush) {
            if (listener != null) listener.onProgress(90, "Post-processing...");
            super.postProcessing(flush);
        }
    }

    public void init(ProgressListener progressListener, Runnable onReady, Runnable onError) {
        new Thread(() -> {
            try {
                File extDir = context.getExternalFilesDir(null);
                if (extDir == null) {
                    if (onError != null) onError.run();
                    return;
                }

                File osmFile = new File(extDir, "routing_data.osm");
                if (!osmFile.exists()) {
                    osmFile = new File(extDir, "routing_data.osm.pbf");
                }
                
                if (!osmFile.exists()) {
                    Log.e(TAG, "OSM File missing: " + osmFile.getAbsolutePath());
                    if (onError != null) onError.run();
                    return;
                }

                File cacheDir = new File(extDir, "graph-cache");

                hopper = new ProgressHopper(progressListener);
                hopper.setOSMFile(osmFile.getAbsolutePath());
                hopper.setGraphHopperLocation(cacheDir.getAbsolutePath());

                // GraphHopper 7.0 Profile Configuration
                hopper.setProfiles(new Profile("foot").setWeighting("fastest"));
                hopper.getCHPreparationHandler().setCHProfiles(new CHProfile("foot"));

                Log.d(TAG, "Starting importOrLoad...");
                hopper.importOrLoad();
                Log.d(TAG, "GraphHopper Ready");

                if (onReady != null) onReady.run();
            } catch (Exception e) {
                Log.e(TAG, "Init failed", e);
                if (onError != null) onError.run();
            }
        }).start();
    }

    public GHResponse getRoute(double sLat, double sLon, double eLat, double eLon) {
        if (hopper == null) return null;
        GHRequest req = new GHRequest(sLat, sLon, eLat, eLon)
                .setProfile("foot")
                .setLocale(Locale.US);
        return hopper.route(req);
    }

    public void close() {
        if (hopper != null) {
            hopper.close();
            hopper = null;
        }
    }

    private void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursive(child);
            }
        }
        fileOrDirectory.delete();
    }
}
