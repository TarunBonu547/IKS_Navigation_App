package com.example.iksnavigationapp.core;

import java.util.Locale;

/**
 * DirectionCalculator provides logic to map a given navigation mode and Nakshatra to a cardinal direction.
 */
public class DirectionCalculator {

    /**
     * Maps the provided navigation mode and Nakshatra string to one of the four cardinal directions (East, South, West, North).
     * @param mode The navigation mode, e.g., "Day Navigation".
     * @param nakshatra The name of the current Nakshatra.
     * @return A string representing the resulting cardinal direction.
     */
    public static String getDirection(String mode, String nakshatra) {
        if (mode == null || nakshatra == null) {
            return "North-East";
        }

        if (mode.equals("Day Navigation")) {
            return "East";
        }


        nakshatra = nakshatra.toLowerCase(Locale.ROOT);

        switch (nakshatra) {

            // EAST GROUP
            case "ashwini":
            case "mrigashira":
            case "ashlesha":
            case "hasta":
            case "anuradha":
            case "uttara ashadha":
            case "purva bhadrapada":
                return "East";

            // SOUTH GROUP
            case "bharani":
            case "ardra":
            case "magha":
            case "chitra":
            case "jyeshtha":
            case "shravana":
            case "uttara bhadrapada":
                return "South";

            // WEST GROUP
            case "krittika":
            case "punarvasu":
            case "purva phalguni":
            case "swati":
            case "mula":
            case "dhanishta":
            case "revati":
                return "West";

            // NORTH GROUP
            case "rohini":
            case "pushya":
            case "uttara phalguni":
            case "vishakha":
            case "purva ashadha":
            case "shatabhisha":
                return "North";

            default:
                return "North-East";
        }
    }
}
