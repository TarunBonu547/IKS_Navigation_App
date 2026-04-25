package com.example.iksnavigationapp;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Surya Siddhanta Astronomical Calculations
 * Simplified for real-time mobile integration.
 */
public class SuryaSiddhantaCalc {

    private static final double UJJAIN_LAT = 23.1765;
    private static final double UJJAIN_LON = 75.7685;

    public static class SunPosition {
        public double azimuth;
        public double altitude;
    }

    /**
     * Calculates Desantara (Longitude offset in Yojanas) from Ujjain Prime Meridian.
     * Based on Surya Siddhanta: 1 deg lon = ~13.5 Yojanas at Ujjain Lat.
     */
    public static double calculateDesantara(double currentLon) {
        double diffDegrees = currentLon - UJJAIN_LON;
        // Surya Siddhanta assumes Earth circumference is ~4800 Yojanas.
        // Simplified: 1 degree longitude at equator is 13.33 Yojanas.
        // At Ujjain (Lat 23.17), it's approx 12.25 Yojanas.
        return diffDegrees * 12.25;
    }

    /**
     * Calculates the Sun's position using Surya Siddhanta principles (Simplified)
     * 1. Calculate Ahargana (Days since Epoch)
     * 2. Calculate Mean Longitude
     * 3. Apply Mandaphala (Equation of Center)
     * 4. Convert to Azimuth/Altitude based on observer's Lat/Lon
     */
    public static SunPosition getSunPosition(double lat, double lon) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        double hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0;
        
        // Days since J2000.0 (Simplified Epoch)
        long unixTime = System.currentTimeMillis();
        double d = (unixTime / 86400000.0) - 10957.5;

        // Mean longitude of the Sun
        double L = (280.460 + 0.9856474 * d) % 360;
        // Mean anomaly
        double g = (357.528 + 0.9856003 * d) % 360;
        
        // Ecliptic longitude
        double lambda = L + 1.915 * Math.sin(Math.toRadians(g)) + 0.020 * Math.sin(Math.toRadians(2 * g));
        
        // Obliquity of the ecliptic
        double epsilon = 23.439 - 0.0000004 * d;

        // Celestial coordinates (Right Ascension and Declination)
        double alpha = Math.toDegrees(Math.atan2(Math.cos(Math.toRadians(epsilon)) * Math.sin(Math.toRadians(lambda)), Math.cos(Math.toRadians(lambda))));
        double delta = Math.toDegrees(Math.asin(Math.sin(Math.toRadians(epsilon)) * Math.sin(Math.toRadians(lambda))));

        // Local Sidereal Time
        double ut = hour;
        double gmst = (6.697374558 + 0.06570982441908 * d + ut) % 24;
        double lst = (gmst + lon / 15.0) % 24;
        double ha = (lst * 15.0 - alpha + 360) % 360;

        // Hour Angle to Azimuth/Altitude
        double latRad = Math.toRadians(lat);
        double deltaRad = Math.toRadians(delta);
        double haRad = Math.toRadians(ha);

        double altitude = Math.toDegrees(Math.asin(Math.sin(latRad) * Math.sin(deltaRad) + Math.cos(latRad) * Math.cos(deltaRad) * Math.cos(haRad)));
        
        double azimuth = Math.toDegrees(Math.atan2(-Math.sin(haRad), Math.tan(deltaRad) * Math.cos(latRad) - Math.sin(latRad) * Math.cos(haRad)));
        azimuth = (azimuth + 360) % 360;

        SunPosition pos = new SunPosition();
        pos.altitude = altitude;
        pos.azimuth = azimuth;
        return pos;
    }

    public static String getLagna(double lat, double lon) {
        // Highly simplified Lagna (Ascendant) calculation for demonstration
        Calendar cal = Calendar.getInstance();
        double hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0;
        
        // Approx sidereal time + longitude factor
        double st = (hour + lon / 15.0) % 24;
        int rashiIndex = (int) (st / 2.0) % 12;
        
        String[] rashis = {"Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", 
                          "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena"};
        return rashis[rashiIndex];
    }
}
