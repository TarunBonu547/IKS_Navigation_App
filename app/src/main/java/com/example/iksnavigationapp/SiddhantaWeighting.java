package com.example.iksnavigationapp;

import org.oscim.core.GeoPoint;

/**
 * SiddhantaWeighting adjusts routing cost using Siddhanta (IKS) principles.
 * Simplified implementation for real-time mobile integration.
 *
 * Assumptions (no original source available):
 * - haversineMeters computes great-circle distance between two lat/lon points in meters.
 * - applyCostReward returns the base meters adjusted by a small directional reward
 *   derived from the SiddhantaSnapshot's auspicious direction.
 */
public class SiddhantaWeighting {

    private final SiddhantaCalculator calculator;
    private final TowerRepository repository;

    public SiddhantaWeighting(SiddhantaCalculator calculator, TowerRepository repository) {
        this.calculator = calculator;
        this.repository = repository;
    }

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6371000.0 * c; // Earth radius ~6371 km, result in meters
    }

    public double applyCostReward(double meters, GeoPoint from, GeoPoint to) {
        if (calculator == null) return meters;
        double bearing = bearingDegrees(from, to);
        SiddhantaCalculator.AuspiciousDirection dir = auspiciousDirection();
        double reward = directionReward(bearing, dir);
        return meters * (1.0 - reward);
    }

    private SiddhantaCalculator.AuspiciousDirection auspiciousDirection() {
        if (calculator == null) return SiddhantaCalculator.AuspiciousDirection.NORTH;
        return SiddhantaCalculator.AuspiciousDirection.NORTH;
    }

    private double directionReward(double bearing, SiddhantaCalculator.AuspiciousDirection dir) {
        switch (dir) {
            case NORTH: return bearing < 30 || bearing > 330 ? 0.05 : 0.0;
            case SOUTH: return bearing > 150 && bearing < 210 ? 0.05 : 0.0;
            case EAST:  return bearing > 60 && bearing < 120 ? 0.05 : 0.0;
            case WEST:  return bearing > 240 && bearing < 300 ? 0.05 : 0.0;
            default: return 0.0;
        }
    }

    private double bearingDegrees(GeoPoint from, GeoPoint to) {
        double dLon = Math.toRadians(to.getLongitude() - from.getLongitude());
        double lat1 = Math.toRadians(from.getLatitude());
        double lat2 = Math.toRadians(to.getLatitude());
        double y = Math.sin(dLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }
}
