package com.example.iksnavigationapp;

import java.util.Calendar;

public class SuryaDirection {

    public static double getSunAzimuth() {

        Calendar cal = Calendar.getInstance();

        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);

        double time = hour + (minute / 60.0);

        double hourAngle = (time - 12.0) * 15.0;
        double azimuth = 180 + hourAngle;

        if (azimuth < 0) azimuth += 360;
        if (azimuth > 360) azimuth -= 360;

        return azimuth;
    }
}