package com.example.iksnavigationapp.core;

import java.util.Calendar;

/**
 * SuryaDirection computes the solar azimuth based on a simplified Surya Siddhanta model.
 * It uses system time to estimate the sun's position relative to the observer.
 */
public class SuryaDirection {

    /**
     * Computes the sun's azimuth in degrees (0-360).
     * Formula:
     * hourAngle = (time - 12) * 15
     * azimuth = 180 + hourAngle
     */
    public static double getSunAzimuth() {
        Calendar cal = Calendar.getInstance();
        double hour = cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60.0);

        // Surya Siddhanta simplified: Hour angle is distance from noon (12:00)
        // 15 degrees per hour
        double hourAngle = (hour - 12) * 15;

        // Azimuth: 180 is South (at Noon). East is 90, West is 270.
        double azimuth = 180 + hourAngle;

        // Normalize to 0-360
        return (azimuth + 360) % 360;
    }
}
