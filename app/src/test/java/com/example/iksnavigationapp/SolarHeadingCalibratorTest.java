package com.example.iksnavigationapp;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SolarHeadingCalibratorTest {

    private static final double LATITUDE = 17.385;
    private static final double LONGITUDE = 78.4867;

    @Test
    public void steadyAimUsesWrappedSunMinusMeanOffset() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        addSamples(calibrator, 71.25, 30);

        SolarHeadingCalibrator.Outcome outcome = calibrator.finish(validSunTime(), LATITUDE, LONGITUDE);
        SuryaSiddhantaSolar.Result sun =
                SuryaSiddhantaSolar.compute(validSunTime(), LATITUDE, LONGITUDE);

        assertTrue(outcome.ok);
        assertEquals(SuryaSiddhantaSolar.wrap180(sun.azimuthDeg - 71.25),
                outcome.offsetDeg, 0.0001);
    }

    @Test
    public void rejectsAimWithSpreadOverThreeDegrees() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        addSamples(calibrator, 0, 15);
        addSamples(calibrator, 10, 15);

        SolarHeadingCalibrator.Outcome outcome = calibrator.finish(validSunTime(), LATITUDE, LONGITUDE);

        assertFalse(outcome.ok);
        assertTrue(outcome.sampleSpreadDeg > 3.0);
    }

    @Test
    public void rejectsSunAltitudeOutsideTenToSixtyDegrees() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        addSamples(calibrator, 125, 30);

        SolarHeadingCalibrator.Outcome outcome =
                calibrator.finish(nightTime(), LATITUDE, LONGITUDE);

        assertFalse(outcome.ok);
        assertEquals("Sun altitude outside 10-60 deg", outcome.reason);
    }

    @Test
    public void circularMeanHandlesSamplesAcrossNorth() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        addSamples(calibrator, 359, 15);
        addSamples(calibrator, 1, 15);

        SolarHeadingCalibrator.Outcome outcome = calibrator.finish(validSunTime(), LATITUDE, LONGITUDE);
        SuryaSiddhantaSolar.Result sun =
                SuryaSiddhantaSolar.compute(validSunTime(), LATITUDE, LONGITUDE);

        assertTrue(outcome.ok);
        assertEquals(SuryaSiddhantaSolar.wrap180(sun.azimuthDeg),
                outcome.offsetDeg, 0.02);
    }

    @Test
    public void applyWrapsIntoZeroToThreeHundredSixty() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        addSamples(calibrator, 100, 30);
        assertTrue(calibrator.finish(validSunTime(), LATITUDE, LONGITUDE).ok);

        double result = calibrator.apply(350);

        assertTrue(result >= 0);
        assertTrue(result < 360);
        assertEquals(15.2, result, 0.3);
    }

    @Test
    public void cameraAimUsesSharedMatrixMathAndRejectsElevationMismatch() {
        SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
        calibrator.begin();
        SuryaSiddhantaSolar.Result sun =
                SuryaSiddhantaSolar.compute(validSunTime(), LATITUDE, LONGITUDE);
        double azimuth = 125.0;
        double elevation = sun.altitudeDeg + 7.0;
        float[] rotationMatrix = new float[9];
        rotationMatrix[2] = (float) -Math.sin(Math.toRadians(azimuth));
        rotationMatrix[5] = (float) -Math.cos(Math.toRadians(azimuth));
        rotationMatrix[8] = (float) -Math.sin(Math.toRadians(elevation));

        SolarHeadingCalibrator.CameraAim aim = null;
        for (int i = 0; i < 30; i++) {
            aim = calibrator.addCameraSample(rotationMatrix);
        }
        SolarHeadingCalibrator.Outcome outcome =
                calibrator.finish(validSunTime(), LATITUDE, LONGITUDE);

        assertEquals(azimuth, aim.azimuthDeg, 0.001);
        assertEquals(elevation, aim.elevationDeg, 0.001);
        assertFalse(outcome.ok);
        assertEquals("Not aimed at the Sun (elevation mismatch)", outcome.reason);
        assertTrue(SolarHeadingCalibrator.cameraElevationMatchesSun(10, 16));
        assertFalse(SolarHeadingCalibrator.cameraElevationMatchesSun(10, 16.01));
    }

    private static void addSamples(SolarHeadingCalibrator calibrator, double azimuth, int count) {
        for (int i = 0; i < count; i++) calibrator.addSample(azimuth);
    }

    private static long validSunTime() {
        return utcTime(2026, Calendar.DECEMBER, 1, 3);
    }

    private static long nightTime() {
        return utcTime(2026, Calendar.DECEMBER, 1, 18);
    }

    private static long utcTime(int year, int month, int day, int hour) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar.set(year, month, day, hour, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}
