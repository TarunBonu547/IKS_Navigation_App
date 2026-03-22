package com.example.iksnavigationapp.data;

/**
 * NakshatraData is a utility class providing access to Nakshatra (lunar mansion) names.
 * It maps the time of day to one of the 27 Nakshatras based on traditional IKS calculations.
 */
public class NakshatraData {
    private static String[] Nakshatras = {
            "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira",
            "Ardra", "Punarvasu", "Pushya", "Ashlesha",
            "Magha", "Purva Phalguni", "Uttara Phalguni",
            "Hasta", "Chitra", "Swati", "Vishakha",
            "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha",
            "Uttara Ashadha", "Shravana", "Dhanishta",
            "Shatabhisha", "Purva Bhadrapada",
            "Uttara Bhadrapada", "Revati"
    };

    /**
     * Calculates and returns the Nakshatra name corresponding to the given hour.
     * @param hour The hour of the day (0-23).
     * @return The name of the Nakshatra associated with that time period.
     */
    public static String getNakshatra(int hour){

        int index = (hour*27)/24;

        return Nakshatras[index];
    }
}
