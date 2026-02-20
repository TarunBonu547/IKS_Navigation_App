package com.example.iksnavigationapp.data;

/**
 * This class provides data for Nakshatras, which are lunar mansions in Hindu astrology.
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
     * Returns the Nakshatra for the given hour.
     */
    public static String getNakshatra(int hour){

        int index = (hour*27)/24;

        return Nakshatras[index];
    }
}
