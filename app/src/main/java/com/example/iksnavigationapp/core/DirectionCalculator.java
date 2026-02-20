package com.example.iksnavigationapp.core;

public class DirectionCalculator {

    public static String getDirection(String mode, String nakshatra) {


        if (mode.equals("Day Navigation")) {
            return "East";
        }


        nakshatra = nakshatra.toLowerCase();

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
