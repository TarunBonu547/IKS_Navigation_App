package com.example.iksnavigationapp.data;

/**
 * NakshatraData provides a mapping between hours of the day and lunar mansions (Nakshatras).
 * It is used to determine the current Nakshatra for celestial-based navigation calculations.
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
     * getNakshatra calculates the specific lunar mansion corresponding to a given hour.
     * It maps the 24-hour day to the 27 Nakshatras used in Indian Knowledge Systems.
     */
    public static String getNakshatra(int hour){

        int index = (hour*27)/24;

        return Nakshatras[index];
    }
}
