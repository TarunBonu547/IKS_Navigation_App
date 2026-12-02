package com.example.iksnavigationapp;

/**
 * Sun-aligned heading calibration (replaces the hard-coded SiddhantaEngine offset).
 *
 * The user points the phone's rear camera at the Sun (or along a gnomon shadow) and taps
 * "Lock". While aiming, feed camera rotation matrices with addCameraSample(). finish()
 * compares the circular mean of those camera azimuths with the Siddhantic solar azimuth
 * and stores the difference as the heading offset.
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

    public static final class CameraAim {
        public final double azimuthDeg;
        public final double elevationDeg;

        private CameraAim(double azimuthDeg, double elevationDeg) {
            this.azimuthDeg = azimuthDeg;
            this.elevationDeg = elevationDeg;
        }
    }

    private double sumSin, sumCos;
    private int n;
    private double sumCameraElevation;
    private int cameraSampleCount;
    private double offsetDeg = 0.0;
    private long calibratedAtMs = -1;

    public void begin() {
        sumSin = 0;
        sumCos = 0;
        n = 0;
        sumCameraElevation = 0;
        cameraSampleCount = 0;
    }

    public void addSample(double rawAzimuthDeg) {
        double r = Math.toRadians(rawAzimuthDeg);
        sumSin += Math.sin(r); sumCos += Math.cos(r); n++;
    }

    public CameraAim addCameraSample(float[] rotationMatrix) {
        if (rotationMatrix == null || rotationMatrix.length < 9) {
            throw new IllegalArgumentException("A 3x3 rotation matrix is required");
        }
        double azimuth = SuryaSiddhantaSolar.norm360(Math.toDegrees(
                Math.atan2(-rotationMatrix[2], -rotationMatrix[5])));
        double elevation = Math.toDegrees(Math.asin(-rotationMatrix[8]));
        addSample(azimuth);
        sumCameraElevation += elevation;
        cameraSampleCount++;
        return new CameraAim(azimuth, elevation);
    }

    public int getSampleCount() {
        return n;
    }

    public double getSampleSpreadDeg() {
        if (n == 0) return Double.NaN;
        double resultant = Math.min(1.0, Math.hypot(sumSin, sumCos) / n);
        return Math.toDegrees(Math.sqrt(Math.max(0,
                -2 * Math.log(Math.max(resultant, 1e-9)))));
    }

    public double getMeanCameraElevationDeg() {
        return cameraSampleCount == 0 ? Double.NaN : sumCameraElevation / cameraSampleCount;
    }

    public Outcome finish(long utcMillis, double latDeg, double lonDeg) {
        if (n < 20) return new Outcome(false, "Hold steady: too few samples", 0, 0, 0, 0);
        SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(utcMillis, latDeg, lonDeg);
        if (sun.altitudeDeg < MIN_ALT_DEG || sun.altitudeDeg > MAX_ALT_DEG)
            return new Outcome(false, "Sun altitude outside 10-60 deg", 0, sun.azimuthDeg, sun.altitudeDeg, 0);
        double meanAz = Math.toDegrees(Math.atan2(sumSin, sumCos));
        double spread = getSampleSpreadDeg();
        if (spread > 3.0)
            return new Outcome(false, "Aim not steady (spread " + Math.round(spread) + " deg)", 0,
                    sun.azimuthDeg, sun.altitudeDeg, spread);
        if (cameraSampleCount > 0
                && !cameraElevationMatchesSun(getMeanCameraElevationDeg(), sun.altitudeDeg)) {
            return new Outcome(false, "Not aimed at the Sun (elevation mismatch)", 0,
                    sun.azimuthDeg, sun.altitudeDeg, spread);
        }
        offsetDeg = SuryaSiddhantaSolar.wrap180(sun.azimuthDeg - meanAz);
        calibratedAtMs = utcMillis;
        return new Outcome(true, "Locked", offsetDeg, sun.azimuthDeg, sun.altitudeDeg, spread);
    }

    static boolean cameraElevationMatchesSun(double cameraElevationDeg, double sunAltitudeDeg) {
        return Math.abs(cameraElevationDeg - sunAltitudeDeg) <= 6.0;
    }

    public boolean isValid(long nowMs) { return calibratedAtMs >= 0 && nowMs - calibratedAtMs <= MAX_AGE_MS; }
    public double getOffsetDeg() { return offsetDeg; }

    /** Use instead of raw + SiddhantaEngine.getTrueNorthOffset(). */
    public double apply(double rawAzimuthDeg) { return SuryaSiddhantaSolar.norm360(rawAzimuthDeg + offsetDeg); }
}
