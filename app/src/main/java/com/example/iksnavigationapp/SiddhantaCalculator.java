package com.example.iksnavigationapp;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * SiddhantaCalculator computes panchanga elements (nakshatra, lagna, auspicious direction,
 * desantara, ghati) for the Siddhāntanav app.
 * Simplified implementation for real-time mobile integration.
 *
 * Assumptions (no original source available):
 * - HYDERABAD_LONGITUDE = 78.4867 (matches MainActivity's currentLon for Hyderabad).
 * - 1 ghati = 24 minutes; calculateGhati derives ghati from the Calendar time-of-day.
 * - Nakshatra is derived from day-of-year modulo 27 (simplified).
 * - Lagna reuses SuryaSiddhantaCalc.getLagna(lat, lon).
 * - Auspicious direction is derived from day of week (simplified mapping).
 * - Desantara reuses SuryaSiddhantaCalc.calculateDesantara(lon).
 */
public class SiddhantaCalculator {

    public static final double HYDERABAD_LONGITUDE = 78.4867;

    public enum AuspiciousDirection { NORTH, SOUTH, EAST, WEST }

    public static class SiddhantaSnapshot {
        public String nakshatra;
        public String lagna;
        public AuspiciousDirection auspiciousDirection;
        public double desantara;

        public String formatDesantara() {
            return String.format(Locale.US, "%.4f Y", desantara);
        }
    }

    public SiddhantaCalculator() {
    }

    public SiddhantaSnapshot calculateNow() {
        Calendar now = Calendar.getInstance();
        SiddhantaSnapshot snapshot = new SiddhantaSnapshot();
        snapshot.nakshatra = getNakshatra(now);
        snapshot.lagna = SuryaSiddhantaCalc.getLagna(17.3850, HYDERABAD_LONGITUDE);
        snapshot.auspiciousDirection = getAuspiciousDirection(now);
        snapshot.desantara = SuryaSiddhantaCalc.calculateDesantara(HYDERABAD_LONGITUDE);
        return snapshot;
    }

    public static double calculateGhati(Calendar time, double longitude) {
        int hour = time.get(Calendar.HOUR_OF_DAY);
        int minute = time.get(Calendar.MINUTE);
        int second = time.get(Calendar.SECOND);
        double totalMinutes = hour * 60 + minute + second / 60.0;
        // 1 ghati = 24 minutes
        return totalMinutes / 24.0;
    }

    private String getNakshatra(Calendar cal) {
        String[] nakshatras = {"Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashirsha",
                "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni",
                "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha",
                "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana",
                "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"};
        int index = cal.get(Calendar.DAY_OF_YEAR) % 27;
        return nakshatras[index];
    }

    private AuspiciousDirection getAuspiciousDirection(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        switch (dow) {
            case Calendar.SUNDAY: return AuspiciousDirection.EAST;
            case Calendar.MONDAY: return AuspiciousDirection.NORTH;
            case Calendar.TUESDAY: return AuspiciousDirection.SOUTH;
            case Calendar.WEDNESDAY: return AuspiciousDirection.WEST;
            case Calendar.THURSDAY: return AuspiciousDirection.NORTH;
            case Calendar.FRIDAY: return AuspiciousDirection.EAST;
            case Calendar.SATURDAY: return AuspiciousDirection.SOUTH;
            default: return AuspiciousDirection.NORTH;
        }
    }
}
