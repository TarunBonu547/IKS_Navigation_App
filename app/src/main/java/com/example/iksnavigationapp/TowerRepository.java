package com.example.iksnavigationapp;

import android.content.Context;
import android.util.Log;
import org.mapsforge.core.model.LatLong;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TowerRepository {
    private static final String TAG = "TowerRepository";
    private static TowerRepository instance;
    private final Map<String, LatLong> cellTowerMap = new HashMap<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean isLoaded = false;

    private TowerRepository() {}

    public static synchronized TowerRepository getInstance() {
        if (instance == null) instance = new TowerRepository();
        return instance;
    }

    public void loadTowersAsync(Context context, Runnable onComplete) {
        executor.execute(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open("hyd_towers_final.csv")))) {
                String line;
                reader.readLine(); // Skip header
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(",");
                    if (parts.length >= 6) {
                        // Columns: mcc, net, area, cell, lon, lat
                        try {
                            String mcc = parts[0];
                            String net = parts[1];
                            String area = parts[2];
                            String cell = parts[3];
                            double lon = Double.parseDouble(parts[4]);
                            double lat = Double.parseDouble(parts[5]);
                            
                            // Composite key for maximum precision
                            String key = mcc + "_" + net + "_" + area + "_" + cell;
                            cellTowerMap.put(key, new LatLong(lat, lon));
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing line: " + line);
                        }
                    } else if (parts.length >= 3) {
                        // Fallback for current CSV format: mcc, area, lat
                        try {
                            String mcc = parts[0];
                            String area = parts[1];
                            double lat = Double.parseDouble(parts[2]);
                            double lon = 78.4867; // Default Hyderabad Longitude
                            cellTowerMap.put(mcc + "_" + area, new LatLong(lat, lon));
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing line: " + line);
                        }
                    }
                }
                isLoaded = true;
                if (onComplete != null) onComplete.run();
                Log.d(TAG, "Loaded " + cellTowerMap.size() + " tower entries.");
            } catch (Exception e) {
                Log.e(TAG, "Failed to load tower database", e);
            }
        });
    }

    public LatLong getTowerLocation(int mcc, int mnc, int lac, int cid) {
        // 1. Try most specific match (Full CID)
        String fullKey = mcc + "_" + mnc + "_" + lac + "_" + cid;
        if (cellTowerMap.containsKey(fullKey)) return cellTowerMap.get(fullKey);
        
        // 2. Fallback to Area (LAC) match
        String areaKey = mcc + "_" + lac;
        return cellTowerMap.get(areaKey);
    }

    public String getNearestTower(double lat, double lon) {
        double minDistance = Double.MAX_VALUE;
        String nearestId = "Unknown Landmark";

        for (Map.Entry<String, LatLong> entry : cellTowerMap.entrySet()) {
            LatLong tower = entry.getValue();
            double dLat = Math.toRadians(tower.latitude - lat);
            double dLon = Math.toRadians(tower.longitude - lon);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(tower.latitude))
                    * Math.sin(dLon / 2) * Math.sin(dLon / 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            double dist = 6371 * c; // Distance in km

            if (dist < minDistance) {
                minDistance = dist;
                nearestId = entry.getKey();
            }
        }
        return nearestId + (minDistance < Double.MAX_VALUE ? String.format(Locale.US, " (%.2f km)", minDistance) : "");
    }

    public boolean isLoaded() { return isLoaded; }

    public java.util.Collection<LatLong> getAllTowerLocations() {
        return cellTowerMap.values();
    }
}
