package com.example.iksnavigationapp;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

/**
 * SensorHandler with Low-Pass Filter for smooth azimuth and strict step debounce.
 */
public class SensorHandler implements SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor stepDetector;
    private final Sensor rotationVector;

    private float currentAzimuth = 0;
    private float smoothedAzimuth = 0;
    private final float ALPHA = 0.2f; // Smoothing constant (Low-Pass Filter)
    
    private long lastStepTimestamp = 0;
    private static final long DEBOUNCE_MS = 450;

    // ── Sun-aligned heading calibration ──
    private SolarHeadingCalibrator calibrator;
    private boolean useFixedOffset = false;
    private boolean calibrating = false;
    private long calibrateEndTime = 0;

    public interface SensorCallback {
        void onStepDetected(float azimuth);
        void onOrientationChanged(float azimuth);
    }

    private final SensorCallback callback;

    public SensorHandler(Context context, SensorCallback callback) {
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        this.rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        this.callback = callback;

        if (this.stepDetector == null) {
            Log.e("SENSOR_CHECK", "Hardware Step Detector NOT found!");
        }
    }

    public void setCalibrator(SolarHeadingCalibrator c) { this.calibrator = c; }
    public void setUseFixedOffset(boolean b) { this.useFixedOffset = b; }
    public void startCalibration(long durationMs) {
        calibrating = true;
        calibrator.begin();
        calibrateEndTime = System.currentTimeMillis() + durationMs;
    }
    public boolean isCalibrating() { return calibrating; }

    public SolarHeadingCalibrator.Outcome finishCalibration(long nowMs, double latDeg, double lonDeg) {
        calibrating = false;
        if (calibrator == null) return null;
        return calibrator.finish(nowMs, latDeg, lonDeg);
    }

    public void start() {
        if (stepDetector != null) {
            sensorManager.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_UI);
        }
        if (rotationVector != null) {
            sensorManager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI);
        }
    }

    public void stop() {
        sensorManager.unregisterListener(this);
    }

    public float getCurrentAzimuth() {
        return currentAzimuth;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            
            float rawAzimuth = (float) Math.toDegrees(orientation[0]);
            rawAzimuth = (rawAzimuth + 360) % 360;

            // --- Collect raw samples during sun-lock calibration ---
            if (calibrating && calibrator != null && System.currentTimeMillis() < calibrateEndTime) {
                calibrator.addSample(rawAzimuth);
            }

            // --- LOW-PASS FILTER (Smoothing Algorithm) ---
            // Handle the 0/360 degree wrap-around discontinuity
            if (Math.abs(rawAzimuth - smoothedAzimuth) > 180) {
                if (rawAzimuth > smoothedAzimuth) smoothedAzimuth += 360;
                else smoothedAzimuth -= 360;
            }
            
            // Formula: smoothedAzimuth = ALPHA * currentReading + (1 - ALPHA) * smoothedAzimuth
            smoothedAzimuth = ALPHA * rawAzimuth + (1 - ALPHA) * smoothedAzimuth;
            
            // Normalize back to 0-360 range
            smoothedAzimuth = (smoothedAzimuth + 360) % 360;
            
            // --- APPLY HEADING OFFSET (calibrated or fixed 1.85 deg) ---
            float corrected;
            if (useFixedOffset) {
                corrected = (smoothedAzimuth + 1.85f) % 360f;
            } else if (calibrator != null && calibrator.isValid(System.currentTimeMillis())) {
                corrected = (float) calibrator.apply(smoothedAzimuth);
            } else {
                corrected = smoothedAzimuth;
            }
            float trueNorthAzimuth = (corrected + 360) % 360;
            currentAzimuth = trueNorthAzimuth;

            if (callback != null) {
                // Pass the True North value to the callback
                callback.onOrientationChanged(currentAzimuth);
            }
        } 
        else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            long currentTime = System.currentTimeMillis();
            // --- STRICT DEBOUNCE ENFORCEMENT ---
            if (currentTime - lastStepTimestamp >= DEBOUNCE_MS) {
                lastStepTimestamp = currentTime;
                Log.d("SENSOR_CHECK", "Physical Step Detected. Smoothed Azimuth: " + currentAzimuth);
                if (callback != null) {
                    callback.onStepDetected(currentAzimuth);
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
