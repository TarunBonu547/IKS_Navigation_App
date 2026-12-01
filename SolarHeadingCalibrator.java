package com.example.iksnavigationapp;

/**
 * Sun-aligned heading calibration (replaces the hard-coded SiddhantaEngine offset).
 *
 * The user points the phone's rear camera at the Sun (or along a gnomon shadow) and taps
 * "Lock". While aiming, feed raw rotation-vector azimuths (device pointing direction,
 * BEFORE any offset) with addSample(). finish() compares the circular mean of those samples
 * with the Siddhantic solar azimuth and stores the difference as the heading offset.
 *
 * The offset absorbs magnetic declination AND local magnetic disturbance at the calibration
 * spot, so it is valid only nearby: re-calibrate after moving far, entering a building or
 * after maxAgeMs. For an upright phone use
 * SensorManager.remapCoordinateSystem(R, AXIS_X, AXIS_Z, R2) before getOrientation().
 */
public class SolarHeadingCalibrator {

    public static final double MIN_ALT_DEG = 10.0;   // low sun: refraction, horizon clutter
    public static final double MAX_ALT_DEG = 60.0;   // high sun: azimuth ill-conditioned, hard to aim
    public static final long MAX_AGE_MS = 10 * 60 * 1000L;

    public static final class Outcome {
        public final boolean ok;
        public final String reason;
        public final double offsetDeg, sunAzimuthDeg, sunAltitudeDeg, sampleSpreadDeg;
        Outcome(boolean ok, String reason, double off, double az, double alt, double spread) {
            this.ok = ok; this.reason = reason; offsetDeg = off;
            sunAzimuthDeg = az; sunAltitudeDeg = alt; sampleSpreadDeg = spread;
        }
    }

    private double sumSin, sumCos;
    private int n;
    private double offsetDeg = 0.0;
    private long calibratedAtMs = -1;

    public void begin() { sumSin = 0; sumCos = 0; n = 0; }

    public void addSample(double rawAzimuthDeg) {
        double r = Math.toRadians(rawAzimuthDeg);
        sumSin += Math.sin(r); sumCos += Math.cos(r); n++;
    }

    public Outcome finish(long utcMillis, double latDeg, double lonDeg) {
        if (n < 20) return new Outcome(false, "Hold steady: too few samples", 0, 0, 0, 0);
        SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(utcMillis, latDeg, lonDeg);
        if (sun.altitudeDeg < MIN_ALT_DEG || sun.altitudeDeg > MAX_ALT_DEG)
            return new Outcome(false, "Sun altitude outside 10-60 deg", 0, sun.azimuthDeg, sun.altitudeDeg, 0);
        double meanAz = Math.toDegrees(Math.atan2(sumSin, sumCos));
        double resultant = Math.hypot(sumSin, sumCos) / n;           // 1 = perfectly steady
        double spread = Math.toDegrees(Math.sqrt(Math.max(0, -2 * Math.log(Math.max(resultant, 1e-9)))));
        if (spread > 3.0)
            return new Outcome(false, "Aim not steady (spread " + Math.round(spread) + " deg)", 0,
                    sun.azimuthDeg, sun.altitudeDeg, spread);
        offsetDeg = SuryaSiddhantaSolar.wrap180(sun.azimuthDeg - meanAz);
        calibratedAtMs = utcMillis;
        return new Outcome(true, "Locked", offsetDeg, sun.azimuthDeg, sun.altitudeDeg, spread);
    }

    public boolean isValid(long nowMs) { return calibratedAtMs >= 0 && nowMs - calibratedAtMs <= MAX_AGE_MS; }
    public double getOffsetDeg() { return offsetDeg; }

    /** Use instead of raw + SiddhantaEngine.getTrueNorthOffset(). */
    public double apply(double rawAzimuthDeg) { return SuryaSiddhantaSolar.norm360(rawAzimuthDeg + offsetDeg); }
}
