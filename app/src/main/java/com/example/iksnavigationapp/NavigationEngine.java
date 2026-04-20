package com.example.iksnavigationapp;

import android.util.Log;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.core.util.LatLongUtils;
import java.util.List;

/**
 * Handles position updates using dead reckoning and route snapping.
 */
public class NavigationEngine {
    private LatLong currentPos;
    private final double R = 6371000.0; // Precise Earth Radius
    private long lastStepTimestamp = 0;
    private double currentSpeedMs = 0;
    private int stepCount = 0;
    private double totalDistance = 0;
    private List<LatLong> activeRoute;

    public NavigationEngine(LatLong startPos) {
        this.currentPos = startPos;
    }

    public void setActiveRoute(List<LatLong> route) {
        this.activeRoute = route;
    }

    public void processStep(float azimuthDegrees, double stepLength) {
        long now = System.currentTimeMillis();
        stepCount++;
        
        if (lastStepTimestamp > 0) {
            double timeDeltaSeconds = (now - lastStepTimestamp) / 1000.0;
            if (timeDeltaSeconds > 0) {
                currentSpeedMs = stepLength / timeDeltaSeconds;
            }
        }
        lastStepTimestamp = now;

        // Calculate raw next position with dynamic step length
        LatLong rawNextPos = calculateNextPosition(currentPos, azimuthDegrees, stepLength);

        // Action 3: Snapping Logic
        if (activeRoute != null && !activeRoute.isEmpty()) {
            currentPos = snapToMarga(rawNextPos, activeRoute);
        } else {
            currentPos = rawNextPos;
        }

        totalDistance += stepLength;
        Log.d("IKS_NAV", "Step! Pos: " + currentPos.getLatitude() + ", " + currentPos.getLongitude());
    }

    /**
     * Action 3: Snapping Logic.
     * Finds the closest point on the route. 
     * Returns the snapped point if within 5m, otherwise returns the original raw point.
     */
    public LatLong snapToMarga(LatLong rawPoint, List<LatLong> route) {
        if (route == null || route.isEmpty()) return rawPoint;

        LatLong closest = route.get(0);
        double minDistance = LatLongUtils.distance(rawPoint, closest);

        for (LatLong p : route) {
            double dist = LatLongUtils.distance(rawPoint, p);
            if (dist < minDistance) {
                minDistance = dist;
                closest = p;
            }
        }

        if (minDistance < 5.0) {
            Log.d("IKS_NAV", "Snapped to Marga! Offset: " + minDistance + "m");
            return new LatLong(closest.getLatitude(), closest.getLongitude());
        }
        
        return rawPoint;
    }

    public LatLong calculateNextPosition(LatLong startPoint, float azimuthDegrees, double distance) {
        double azimuth = Math.toRadians(azimuthDegrees);
        double currentLat = startPoint.getLatitude();
        double currentLon = startPoint.getLongitude();

        // Convert distance in meters to change in latitude/longitude
        // 111,111m is approx 1 degree of latitude
        double deltaLat = (distance * Math.cos(azimuth)) / 111111.0;
        double deltaLon = (distance * Math.sin(azimuth)) / (111111.0 * Math.cos(Math.toRadians(currentLat)));

        return new LatLong(currentLat + deltaLat, currentLon + deltaLon);
    }

    public LatLong getCurrentPos() { return currentPos; }
    public double getSpeedMs() { return currentSpeedMs; }
    public double getSpeedKmh() { return currentSpeedMs * 3.6; }
    public int getStepCount() { return stepCount; }
    public double getTotalDistanceWalked() { return totalDistance; }
    public void setCurrentPosition(LatLong pos) { this.currentPos = pos; }

    private double distanceBetween(LatLong a, LatLong b) {
        return LatLongUtils.distance(a, b);
    }
}
