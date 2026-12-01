package com.example.iksnavigationapp;

/**
 * Sun position computed with Surya Siddhanta parameters (Burgess translation, 1860).
 *
 * What is Siddhantic here: civil days / sun revolutions per Mahayuga (mean motion),
 * Kali-epoch ahargana at Ujjain, sun's apogee (mandocca) 77 deg 17', epicycle of
 * 14 deg varying to 13 deg 40' (mandaphala), and the 24 deg obliquity used for declination.
 * What is standard spherical trigonometry (identical in the Siddhanta's sine/shanku
 * methods): the conversion from declination and hour angle to azimuth/altitude.
 * Precession is applied with a linear ayanamsa (zero near 285 CE) to move from the
 * sidereal frame of the text to the tropical frame of the sky.
 *
 * Pure Java, no Android dependencies, so it can be unit tested on the JVM.
 */
public final class SuryaSiddhantaSolar {

    private static final double CIVIL_DAYS_MAHAYUGA = 1577917828.0;
    private static final double SUN_REVOLUTIONS = 4320000.0;
    private static final double SUN_APOGEE_DEG = 77.0 + 17.0 / 60.0;
    private static final double KALI_EPOCH_JD = 588465.5;      // midnight at Ujjain
    private static final double UJJAIN_LON_DEG = 75.7685;
    private static final double OBLIQUITY_DEG = 24.0;           // Surya Siddhanta value
    private static final double AYANAMSA_RATE_DEG_PER_YEAR = 50.29 / 3600.0;
    private static final double AYANAMSA_ZERO_YEAR = 285.0;

    public static final class Result {
        public final double azimuthDeg;      // clockwise from true north, 0..360
        public final double altitudeDeg;
        public final double declinationDeg;
        public final double equationOfTimeMin;
        Result(double az, double alt, double dec, double eot) {
            azimuthDeg = az; altitudeDeg = alt; declinationDeg = dec; equationOfTimeMin = eot;
        }
    }

    private SuryaSiddhantaSolar() {}

    /** @param utcMillis Unix time in ms (UTC). @param latDeg north positive. @param lonDeg east positive. */
    public static Result compute(long utcMillis, double latDeg, double lonDeg) {
        double jd = utcMillis / 86400000.0 + 2440587.5;
        double year = 1970.0 + utcMillis / (365.2425 * 86400000.0);

        double ahargana = jd + UJJAIN_LON_DEG / 360.0 - KALI_EPOCH_JD;
        double meanSid = frac(ahargana * SUN_REVOLUTIONS / CIVIL_DAYS_MAHAYUGA) * 360.0;

        double anomaly = Math.toRadians(norm360(meanSid - SUN_APOGEE_DEG));
        double circumference = 14.0 - (20.0 / 60.0) * Math.abs(Math.sin(anomaly));
        double mandaphala = Math.toDegrees(Math.asin(circumference / 360.0 * Math.sin(anomaly)));

        double ayanamsa = (year - AYANAMSA_ZERO_YEAR) * AYANAMSA_RATE_DEG_PER_YEAR;
        double meanTrop = norm360(meanSid + ayanamsa);
        double trueTrop = norm360(meanSid - mandaphala + ayanamsa);

        double eps = Math.toRadians(OBLIQUITY_DEG);
        double lam = Math.toRadians(trueTrop);
        double dec = Math.asin(Math.sin(eps) * Math.sin(lam));
        double ra = norm360(Math.toDegrees(Math.atan2(Math.cos(eps) * Math.sin(lam), Math.cos(lam))));
        double eotDeg = wrap180(meanTrop - ra);

        double utHours = (utcMillis % 86400000L) / 3600000.0;
        double hourAngle = Math.toRadians(15.0 * (utHours - 12.0) + lonDeg + eotDeg);

        double phi = Math.toRadians(latDeg);
        double alt = Math.asin(Math.sin(phi) * Math.sin(dec) + Math.cos(phi) * Math.cos(dec) * Math.cos(hourAngle));
        double az = Math.atan2(Math.sin(hourAngle),
                Math.cos(hourAngle) * Math.sin(phi) - Math.tan(dec) * Math.cos(phi));
        return new Result(norm360(Math.toDegrees(az) + 180.0), Math.toDegrees(alt),
                Math.toDegrees(dec), eotDeg * 4.0);
    }

    static double frac(double x) { return x - Math.floor(x); }
    static double norm360(double a) { a %= 360.0; return a < 0 ? a + 360.0 : a; }
    static double wrap180(double a) { a = norm360(a); return a > 180.0 ? a - 360.0 : a; }
}
