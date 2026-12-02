package com.example.iksnavigationapp;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.iksnavigationapp.databinding.ActivityMainBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.common.util.concurrent.ListenableFuture;
import com.graphhopper.GHResponse;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.PointList;

import org.oscim.android.MapView;
import org.oscim.android.canvas.AndroidBitmap;
import org.oscim.android.canvas.AndroidGraphics;
import org.oscim.core.GeoPoint;
import org.oscim.core.MapPosition;
import org.oscim.map.Map;
import org.oscim.theme.VtmThemes;
import org.oscim.tiling.source.mapfile.MapFileTileSource;
import org.oscim.layers.tile.vector.VectorTileLayer;
import org.oscim.layers.tile.buildings.BuildingLayer;
import org.oscim.layers.tile.vector.labeling.LabelLayer;
import org.oscim.layers.marker.ItemizedLayer;
import org.oscim.layers.marker.MarkerItem;
import org.oscim.layers.marker.MarkerSymbol;
import org.oscim.layers.PathLayer;
import org.oscim.theme.styles.LineStyle;
import org.oscim.event.Gesture;
import org.oscim.event.GestureListener;
import org.oscim.event.MotionEvent;
import org.oscim.layers.Layer;
import org.oscim.backend.canvas.Paint;

import org.mapsforge.map.android.graphics.AndroidGraphicFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Siddhāntanav - Premium IKS Navigation
 * Fully Offline with GraphHopper 11.0, and local VTM.
 */
public class MainActivity extends AppCompatActivity {
    private enum MapSelectionMode { NONE, SETTING_START, SETTING_END, LOCKED_START, LOCKED_END }
    public enum HeadingMode { RAW, FIXED_185, SUN_CALIBRATED }

    private static final double YOJANA_KM = 8.0;
    private double currentLat = 17.3850; // Hyderabad
    private double currentLon = 78.4867;
    private MapSelectionMode mapSelectionMode = MapSelectionMode.NONE;
    private ActivityMainBinding binding;
    private static final String TAG = "Siddhantanav";
    private static final GeoPoint CHARMINAR = new GeoPoint(17.3616, 78.4747);

    private Map vtmMap;
    private PathLayer routeLayer;
    private ItemizedLayer markersLayer;
    private ItemizedLayer towersLayer;
    private MarkerItem startMarker, endMarker, navPointer;

    private RoutingManager routingManager;
    private PointList routePointList = null;
    private PointList saffronPoints, bluePoints, greyPoints;
    private PathLayer saffronLayer, saffronGlowLayer, blueLayer, greyLayer;
    private int pdrRouteIndex = 0;
    private GeoPoint startPoint, endPoint;
    private final SiddhantaCalculator siddhantaCalculator = new SiddhantaCalculator();
    private SiddhantaWeighting siddhantaWeighting;

    private boolean isInitialized = false;
    private boolean isNavigating = false;
    private boolean isNavigationPaused = false;
    private boolean compassMonitoring = false;
    private boolean isSiddhantaMode = false;
    private boolean isARMode = false;
    private boolean isMetric = false;
    private boolean stepMonitoring = false;
    private int stepCount = 0;
    private int distanceTestSteps = 0;
    private boolean calibratingStride = false;
    private double pendingStrideCalibrationDistanceM = 0;
    private float savedCalibratedStrideM = 0;
    private double lastTrialStrideM = Double.NaN;
    private double lastTrialEstimatedDistanceM = Double.NaN;
    private int selectedRouteIndex = 0;
    private boolean hasHeadingReading = false;
    private boolean plannerSelectionPending = false;
    private static final String HEADING_TEST_PREFERENCES = "heading_test_preferences";
    private static final String HEADING_TEST_HEADER = "timestamp,trial_id,route_id,true_bearing,raw_az,fixed185_az,calibrated_az,sun_az,sun_alt,offset,lock_ok,lat,lon,selected_method";
    private static final String LEGACY_HEADING_TEST_HEADER = "timestamp,method,raw_az,corrected_az,sun_az,sun_alt,offset,lat,lon";
    private static final String DISTANCE_TEST_PREFERENCES = "distance_test_preferences";
    private static final String CLOCK_TEST_HEADER = "timestamp,clock_error_min,offset_deg,sun_az,sun_alt";
    private static final String SETUP_TEST_HEADER = "timestamp,device_model,android_version,app_version,placement,site,notes";
    private boolean setupPromptAttempted;
    private boolean setupDialogShowing;

    // ── Sun-aligned heading calibration ──
    private final SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
    private boolean useFixedOffset = false;      // toggle: fixed 1.85 deg vs calibrated
    private boolean calibrating = false;
    private long calibrateEndTime = 0;
    private int calibrationSampleCount = 0;
    private HeadingMode headingMode = HeadingMode.RAW;
    private SolarHeadingCalibrator.Outcome calibrationOutcome;
    private boolean synchronizingHeadingControl;
    private TextView tvCalibLabel;               // shows reason + offset
    private double latestCameraAzimuth = Double.NaN;
    private double latestCameraElevation = Double.NaN;

    private SensorManager sensorManager;
    private Sensor rotationSensor, stepDetectorSensor;
    private float currentBearing = 0f;
    private float lastRawAzimuth = 0f;
    private BottomSheetBehavior<View> navigationSheetBehavior;
    private static final int COLOR_EMERALD = 0xFF2ECC71;
    private static final int COLOR_RUBY = 0xFFE74C3C;

    private android.graphics.Bitmap startNeedleBitmap;
    private android.graphics.Bitmap endNeedleBitmap;
    private MarkerSymbol startNeedleSymbol;
    private MarkerSymbol endNeedleSymbol;
    private ItemizedLayer needleLayer;
    private MarkerItem tempStartMarker;
    private MarkerItem tempEndMarker;
    private androidx.activity.result.ActivityResultLauncher<String[]> locationPermissionRequest;
    private androidx.activity.result.ActivityResultLauncher<String> activityRecognitionPermissionRequest;
    private androidx.activity.result.ActivityResultLauncher<String> stepCounterPermissionRequest;
    private static final String STATE_CURRENT_SCREEN = "current_screen";
    private String currentScreen = "home";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidGraphicFactory.createInstance(getApplication());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        migrateLegacyHeadingCsv();

        ViewCompat.setOnApplyWindowInsetsListener(binding.glassHeader, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            MarginLayoutParams mlp = (MarginLayoutParams) v.getLayoutParams();
            mlp.topMargin = systemBars.top + (int) (16 * getResources().getDisplayMetrics().density);
            v.setLayoutParams(mlp);
            return insets;
        });

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        isMetric = getSharedPreferences("siddhantanav_preferences", MODE_PRIVATE)
                .getBoolean("metric_units", true);
        savedCalibratedStrideM = getSharedPreferences(DISTANCE_TEST_PREFERENCES, MODE_PRIVATE)
                .getFloat("calibrated_stride_m", 0);

        initMap();

        setupMarkers();

        setupBottomSheet();
        setupInteraction();
        updatePanchanga();
        animateUIEntrance();

        locationPermissionRequest = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineLocationGranted = result.getOrDefault(android.Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean phoneStateGranted = result.getOrDefault(android.Manifest.permission.READ_PHONE_STATE, false);
                if (fineLocationGranted != null && fineLocationGranted && phoneStateGranted != null && phoneStateGranted) {
                    calibrateVedicLandmark();
                } else {
                    com.google.android.material.snackbar.Snackbar.make(binding.getRoot(), "Vedic Calibration requires Landmark access.", com.google.android.material.snackbar.Snackbar.LENGTH_INDEFINITE).show();
                }
                refreshDashboardState();
            }
        );
        activityRecognitionPermissionRequest = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startNavigation();
                    } else {
                        Toast.makeText(this, "Activity recognition permission is required for step counting.",
                                Toast.LENGTH_LONG).show();
                    }
                });
        stepCounterPermissionRequest = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) startStepMonitoring();
                    else {
                        calibratingStride = false;
                        pendingStrideCalibrationDistanceM = 0;
                        Toast.makeText(this, "Activity recognition permission is required for step counting.",
                                Toast.LENGTH_LONG).show();
                    }
                    refreshFeatureScreen();
                });

        setupNavigationShell(savedInstanceState);

        binding.mapView.setAlpha(1.0f);
        if (hasLocationPermission() && hasPhoneStatePermission()) {
            calibrateVedicLandmark();
        } else {
            locationPermissionRequest.launch(new String[]{
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.READ_PHONE_STATE
            });
        }

        animationHandler.post(animationRunnable);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_CURRENT_SCREEN, currentScreen);
        super.onSaveInstanceState(outState);
    }

    private void setupNavigationShell(Bundle savedInstanceState) {
        binding.mainBottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                showFeatureScreen("home");
            } else if (itemId == R.id.navigation_map) {
                showMapScreen();
            } else if (itemId == R.id.navigation_live) {
                showFeatureScreen("navigation");
            } else if (itemId == R.id.navigation_compass) {
                showFeatureScreen("compass");
            } else if (itemId == R.id.navigation_settings) {
                showFeatureScreen("settings");
            } else {
                return false;
            }
            return true;
        });

        if (savedInstanceState != null) {
            currentScreen = savedInstanceState.getString(STATE_CURRENT_SCREEN, "home");
        }
        activateScreen(currentScreen);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!"home".equals(currentScreen)) {
                    showFeatureScreen("home");
                } else {
                    finish();
                }
            }
        });
    }

    private void activateScreen(String screen) {
        if ("map".equals(screen)) {
            showMapScreen();
            return;
        }
        showFeatureScreen(screen);
    }

    public void showMapScreen() {
        showMapBackedScreen("map");
    }

    public void showFeatureScreen(String screen) {
        if ("map".equals(screen) || "route_planner".equals(screen) || "navigation".equals(screen)) {
            showMapBackedScreen(screen);
            return;
        }

        currentScreen = screen;
        binding.mapExperience.setVisibility(View.GONE);
        binding.featureScreenHost.setVisibility(View.VISIBLE);
        binding.featureScreenHost.setBackgroundColor(getColor(R.color.app_bg));

        androidx.fragment.app.Fragment fragment = createFeatureFragment(screen);
        displayFragment(screen, fragment);
        if ("home".equals(screen)) refreshDashboardState();

        int selectedItem = "compass".equals(screen) ? R.id.navigation_compass
                : "settings".equals(screen) ? R.id.navigation_settings
                : R.id.navigation_home;
        binding.mainBottomNavigation.getMenu().findItem(selectedItem).setChecked(true);
    }

    private void showMapBackedScreen(String screen) {
        currentScreen = screen;
        binding.mapExperience.setVisibility(View.VISIBLE);
        binding.featureScreenHost.setVisibility(View.VISIBLE);
        binding.featureScreenHost.setBackgroundColor(Color.TRANSPARENT);
        setLegacyMapOverlaysVisible(false);

        androidx.fragment.app.Fragment fragment;
        if ("route_planner".equals(screen)) {
            fragment = new RoutePlannerFragment();
        } else if ("navigation".equals(screen)) {
            fragment = new LiveNavigationFragment();
        } else {
            fragment = new MapControlsFragment();
        }
        displayFragment(screen, fragment);

        int selectedItem = "navigation".equals(screen)
                ? R.id.navigation_live : R.id.navigation_map;
        binding.mainBottomNavigation.getMenu().findItem(selectedItem).setChecked(true);
    }

    private androidx.fragment.app.Fragment createFeatureFragment(String screen) {
        String tag = "screen:" + screen;
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        androidx.fragment.app.Fragment existing = fragmentManager.findFragmentByTag(tag);
        if (existing != null) return existing;
        if ("home".equals(screen)) return new HomeDashboardFragment();
        if ("compass".equals(screen)) return new CompassFragment();
        if ("sun_calibration".equals(screen)) return new SunCalibrationFragment();
        return FeatureScreenFragment.newInstance(screen);
    }

    private void displayFragment(String screen, androidx.fragment.app.Fragment fragment) {
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        String tag = "screen:" + screen;
        androidx.fragment.app.Fragment existing = fragmentManager.findFragmentByTag(tag);
        androidx.fragment.app.FragmentTransaction transaction = fragmentManager.beginTransaction()
                .setReorderingAllowed(true);
        for (androidx.fragment.app.Fragment currentFragment : fragmentManager.getFragments()) {
            if (currentFragment.getId() == R.id.featureScreenHost
                    && currentFragment != existing && !currentFragment.isHidden()) {
                transaction.hide(currentFragment);
            }
        }

        if (existing == null) {
            transaction.add(R.id.featureScreenHost, fragment, tag);
        } else if (existing.isHidden()) {
            transaction.show(existing);
        }
        transaction.commitNow();
    }

    private void setLegacyMapOverlaysVisible(boolean visible) {
        int visibility = visible ? View.VISIBLE : View.GONE;
        binding.glassHeader.setVisibility(visibility);
        binding.navSelectionCard.setVisibility(visibility);
        binding.btnMyLocation.setVisibility(visibility);
        binding.holographicTelemetry.setVisibility(visibility);
        binding.navigationBottomSheet.setVisibility(View.GONE);
    }

    public void beginPlannerPointSelection(boolean selectingStart) {
        plannerSelectionPending = true;
        currentScreen = "map";
        binding.mapExperience.setVisibility(View.VISIBLE);
        binding.featureScreenHost.setVisibility(View.GONE);
        setLegacyMapOverlaysVisible(false);
        binding.mainBottomNavigation.getMenu().findItem(R.id.navigation_map).setChecked(true);
        mapSelectionMode = selectingStart ? MapSelectionMode.SETTING_START : MapSelectionMode.SETTING_END;
        showTempMarker(selectingStart);
        Toast.makeText(this, selectingStart
                ? "Tap the map to choose the start point"
                : "Tap the map to choose the destination", Toast.LENGTH_SHORT).show();
    }

    String getPlannerStartLabel() {
        return formatPlannerPoint(startPoint);
    }

    String getPlannerEndLabel() {
        return formatPlannerPoint(endPoint);
    }

    String getPlannerRouteSummary(int index) {
        TextView value = index == 0 ? binding.tvSaffronEta
                : index == 1 ? binding.tvBlueEta : binding.tvGreyEta;
        CharSequence summary = value.getText();
        return summary == null || summary.length() == 0 || summary.toString().startsWith("--")
                ? getString(R.string.route_waiting) : summary.toString();
    }

    private String formatPlannerPoint(GeoPoint point) {
        return point == null ? getString(R.string.choose_on_map)
                : String.format(Locale.US, "%.5f, %.5f", point.getLatitude(), point.getLongitude());
    }

    boolean hasRouteEndpoints() {
        return startPoint != null && endPoint != null;
    }

    boolean hasRoutes() {
        return routePointList != null && routePointList.size() > 1;
    }

    int getSelectedRouteIndex() {
        return selectedRouteIndex;
    }

    public void calculateRoutes() {
        if (!hasRouteEndpoints()) {
            Toast.makeText(this, R.string.set_points_first, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isRoutingEngineReady()) {
            Toast.makeText(this, R.string.status_routing_loading, Toast.LENGTH_SHORT).show();
            return;
        }
        calcThreePaths();
    }

    public void selectRoute(int index) {
        if (index == 0) focusRouteCard(binding.cardRouteSaffron);
        else if (index == 1) focusRouteCard(binding.cardRouteBlue);
        else if (index == 2) focusRouteCard(binding.cardRouteGrey);
    }

    public void swapRouteEndpoints() {
        GeoPoint previousStart = startPoint;
        startPoint = endPoint;
        endPoint = previousStart;

        if (markersLayer != null) {
            if (startMarker != null) markersLayer.removeItem(startMarker);
            if (endMarker != null) markersLayer.removeItem(endMarker);
            startMarker = startPoint == null ? null : new MarkerItem("Start", "", startPoint);
            endMarker = endPoint == null ? null : new MarkerItem("End", "", endPoint);
            if (startMarker != null) {
                startMarker.setMarker(startNeedleSymbol);
                markersLayer.addItem(startMarker);
            }
            if (endMarker != null) {
                endMarker.setMarker(endNeedleSymbol);
                markersLayer.addItem(endMarker);
            }
            vtmMap.updateMap(true);
        }
        selectedRouteIndex = 0;
        routePointList = null;
        if (hasRouteEndpoints()) calcThreePaths();
        refreshRoutePlannerScreen();
    }

    public void zoomMap(double factor) {
        if (vtmMap == null) return;
        MapPosition position = new MapPosition();
        vtmMap.viewport().getMapPosition(position);
        double newScale = Math.max(1.0, Math.min(1 << 20, position.scale * factor));
        GeoPoint center = position.getGeoPoint();
        vtmMap.setMapPosition(center.getLatitude(), center.getLongitude(), newScale);
        vtmMap.updateMap(true);
    }

    private void refreshRoutePlannerScreen() {
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentByTag("screen:route_planner");
        if (fragment instanceof RoutePlannerFragment) {
            ((RoutePlannerFragment) fragment).refresh();
        }
    }

    private void refreshLiveNavigationScreen() {
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentByTag("screen:navigation");
        if (fragment instanceof LiveNavigationFragment) {
            ((LiveNavigationFragment) fragment).refresh();
        }
    }

    private void refreshCompassAndCalibrationScreens() {
        if ("compass".equals(currentScreen)) {
            androidx.fragment.app.Fragment compass =
                    getSupportFragmentManager().findFragmentByTag("screen:compass");
            if (compass instanceof CompassFragment) {
                ((CompassFragment) compass).refreshHeading();
            }
        } else if ("sun_calibration".equals(currentScreen)) {
            androidx.fragment.app.Fragment calibration =
                    getSupportFragmentManager().findFragmentByTag("screen:sun_calibration");
            if (calibration instanceof SunCalibrationFragment) {
                ((SunCalibrationFragment) calibration).refresh();
            }
        }
    }

    private void refreshFeatureScreen() {
        androidx.fragment.app.Fragment fragment =
                getSupportFragmentManager().findFragmentByTag("screen:" + currentScreen);
        if (fragment instanceof FeatureScreenFragment) {
            ((FeatureScreenFragment) fragment).refresh();
        }
    }

    private void hideFeatureFragments() {
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        androidx.fragment.app.FragmentTransaction transaction = fragmentManager.beginTransaction();
        boolean hasFragments = false;
        for (androidx.fragment.app.Fragment fragment : fragmentManager.getFragments()) {
            if (fragment.getId() == R.id.featureScreenHost && fragment.isVisible()) {
                transaction.hide(fragment);
                hasFragments = true;
            }
        }
        if (hasFragments) {
            transaction.commit();
        } else {
            transaction.commitNow();
        }
    }

    boolean isOfflineMapAvailable() {
        File externalFiles = getExternalFilesDir(null);
        File mapFile = externalFiles == null ? null : new File(externalFiles, "hyderabad.map");
        return mapFile != null && mapFile.isFile() && mapFile.length() > 0;
    }

    boolean isRoutingEngineReady() {
        return routingManager != null && routingManager.isReady();
    }

    boolean isCompassSensorAvailable() {
        return rotationSensor != null;
    }

    boolean isSunCalibrationValid() {
        return calibrator.isValid(System.currentTimeMillis());
    }

    HeadingMode getHeadingMode() {
        return headingMode;
    }

    void setHeadingMode(HeadingMode mode) {
        headingMode = mode;
        useFixedOffset = mode == HeadingMode.FIXED_185;
        if (binding != null && binding.cbFixedOffset.isChecked() != useFixedOffset) {
            synchronizingHeadingControl = true;
            binding.cbFixedOffset.setChecked(useFixedOffset);
            synchronizingHeadingControl = false;
        }
        refreshCompassAndCalibrationScreens();
        refreshLiveNavigationScreen();
    }

    float getCurrentHeading() {
        return currentBearing;
    }

    boolean hasHeadingReading() {
        return hasHeadingReading;
    }

    String getRawHeadingLabel() {
        return hasHeadingReading
                ? getString(R.string.compass_raw_heading_value, lastRawAzimuth)
                : getString(R.string.compass_raw_heading_unavailable);
    }

    String getHeadingTestSummary() {
        long now = System.currentTimeMillis();
        String raw = hasHeadingReading
                ? String.format(Locale.US, "%.1f°", lastRawAzimuth) : "—";
        String fixed = hasHeadingReading
                ? String.format(Locale.US, "%.1f°", wrapAzimuth(lastRawAzimuth + 1.85)) : "—";
        String calibrated = hasHeadingReading && calibrator.isValid(now)
                ? String.format(Locale.US, "%.1f°", calibrator.apply(lastRawAzimuth)) : "—";
        String lockAge;
        if (calibrationCompletedAtMs < 0) {
            lockAge = getString(R.string.heading_test_lock_never);
        } else {
            long ageMs = Math.max(0, now - calibrationCompletedAtMs);
            lockAge = String.format(Locale.US, "%d min %02d sec",
                    ageMs / 60000, (ageMs % 60000) / 1000);
        }
        String summary = getString(R.string.heading_test_live_summary, raw, fixed, calibrated, lockAge);
        if (isHeadingLockExpired()) {
            summary += "\n" + getString(R.string.heading_test_lock_warning);
        }
        return summary;
    }

    boolean isHeadingLockExpired() {
        return calibrationCompletedAtMs >= 0
                && System.currentTimeMillis() - calibrationCompletedAtMs > SolarHeadingCalibrator.MAX_AGE_MS;
    }

    String getHeadingModeLabel() {
        if (headingMode == HeadingMode.FIXED_185) {
            return getString(R.string.compass_mode_fixed_label);
        }
        if (headingMode == HeadingMode.SUN_CALIBRATED) {
            return calibrator.isValid(System.currentTimeMillis())
                    ? getString(R.string.compass_mode_sun_active)
                    : getString(R.string.compass_mode_sun_unavailable);
        }
        return getString(R.string.compass_mode_raw_label);
    }

    int getCalibrationSampleCount() {
        return calibrationSampleCount;
    }

    String getSolarAzimuthLabel() {
        SuryaSiddhantaSolar.Result sun = getCurrentSolarPosition();
        return getString(R.string.sun_value_degrees, getString(R.string.sun_azimuth),
                sun.azimuthDeg);
    }

    String getSolarAltitudeLabel() {
        SuryaSiddhantaSolar.Result sun = getCurrentSolarPosition();
        return getString(R.string.sun_value_degrees, getString(R.string.sun_altitude),
                sun.altitudeDeg);
    }

    String getLocalTimeLabel() {
        java.text.DateFormat format = java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, Locale.getDefault());
        return getString(R.string.sun_value_text, getString(R.string.sun_time),
                format.format(new java.util.Date()));
    }

    String getSolarCoordinatesLabel() {
        double[] coordinates = getCalibrationCoordinates();
        return getString(R.string.sun_coordinates_value, coordinates[0], coordinates[1]);
    }

    String getCalibrationOffsetLabel() {
        if (!calibrator.isValid(System.currentTimeMillis())) {
            return getString(R.string.sun_value_text, getString(R.string.sun_offset),
                    getString(R.string.sun_expired));
        }
        return getString(R.string.sun_value_degrees, getString(R.string.sun_offset),
                calibrator.getOffsetDeg());
    }

    String getCalibrationValidityLabel() {
        if (!calibrator.isValid(System.currentTimeMillis())) {
            return getString(R.string.sun_value_text, getString(R.string.sun_validity),
                    getString(R.string.sun_expired));
        }
        long remainingMs = getCalibrationRemainingMs();
        int remainingMinutes = (int) Math.max(0, (remainingMs + 59999) / 60000);
        return getString(R.string.sun_valid_until, remainingMinutes);
    }

    String getCalibrationResultLabel() {
        if (calibrating) {
            SuryaSiddhantaSolar.Result sun = getCurrentSolarPosition();
            double spread = calibrator.getSampleSpreadDeg();
            String cameraAzimuth = Double.isNaN(latestCameraAzimuth)
                    ? "—" : String.format(Locale.US, "%.1f°", latestCameraAzimuth);
            String cameraElevation = Double.isNaN(latestCameraElevation)
                    ? "—" : String.format(Locale.US, "%.1f°", latestCameraElevation);
            String sampleSpread = Double.isNaN(spread)
                    ? "—" : String.format(Locale.US, "%.2f°", spread);
            return getString(R.string.sun_calibrating_live, cameraAzimuth, cameraElevation,
                    sun.azimuthDeg, sun.altitudeDeg, calibrationSampleCount, sampleSpread);
        }
        if (calibrationOutcome != null) {
            return getString(R.string.sun_calibration_result_spread,
                    calibrationOutcome.reason, calibrationOutcome.sampleSpreadDeg);
        }
        if (calibrator.isValid(System.currentTimeMillis())) {
            return getString(R.string.sun_calibration_result_spread, "Locked",
                    calibrator.getSampleSpreadDeg());
        }
        return getString(R.string.sun_idle);
    }

    private long getCalibrationRemainingMs() {
        if (calibrationCompletedAtMs < 0) return 0;
        return Math.max(0, SolarHeadingCalibrator.MAX_AGE_MS
                - (System.currentTimeMillis() - calibrationCompletedAtMs));
    }

    private long calibrationCompletedAtMs = -1;

    private double[] getCalibrationCoordinates() {
        if (startPoint != null) {
            return new double[]{startPoint.getLatitude(), startPoint.getLongitude()};
        }
        return new double[]{CHARMINAR.getLatitude(), CHARMINAR.getLongitude()};
    }

    private SuryaSiddhantaSolar.Result getCurrentSolarPosition() {
        double[] coordinates = getCalibrationCoordinates();
        return SuryaSiddhantaSolar.compute(System.currentTimeMillis(), coordinates[0], coordinates[1]);
    }

    void startCompassMonitoring() {
        if (rotationSensor == null || compassMonitoring) return;
        sensorManager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        compassMonitoring = true;
    }

    void stopCompassMonitoring() {
        if (!compassMonitoring) return;
        if (!isNavigating) {
            sensorManager.unregisterListener(sensorListener, rotationSensor);
        }
        compassMonitoring = false;
    }

    void startSunLockFromScreen() {
        if (rotationSensor == null) {
            calibrationOutcome = new SolarHeadingCalibrator.Outcome(false,
                    getString(R.string.compass_sensor_missing), 0, 0, 0, 0);
            refreshCompassAndCalibrationScreens();
            return;
        }
        startCompassMonitoring();
        startSunLock();
    }

    private float applySelectedHeading(float rawAzimuth, long now) {
        if (headingMode == HeadingMode.FIXED_185) return (rawAzimuth + 1.85f) % 360f;
        if (headingMode == HeadingMode.SUN_CALIBRATED && calibrator.isValid(now)) {
            return (float) calibrator.apply(rawAzimuth);
        }
        return rawAzimuth;
    }

    void refreshDashboardState() {
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentByTag("screen:home");
        if (fragment instanceof HomeDashboardFragment) {
            ((HomeDashboardFragment) fragment).refreshStatus();
        }
    }

    class TouchLayer extends org.oscim.layers.Layer implements org.oscim.event.GestureListener {

        public TouchLayer(Map map) { super(map); }

        @Override
        public boolean onGesture(org.oscim.event.Gesture g, org.oscim.event.MotionEvent e) {
            if (g == org.oscim.event.Gesture.TAP) {
                GeoPoint p = vtmMap.viewport().fromScreenPoint(e.getX(), e.getY());
                if (mapSelectionMode == MapSelectionMode.SETTING_START) {
                    boolean returnToPlanner = plannerSelectionPending;
                    runOnUiThread(() -> {
                        confirmStartPoint(p);
                        getNearestLandmark(p);
                        if (returnToPlanner) {
                            plannerSelectionPending = false;
                            showFeatureScreen("route_planner");
                        }
                    });
                    return true;
                } else if (mapSelectionMode == MapSelectionMode.SETTING_END) {
                    boolean returnToPlanner = plannerSelectionPending;
                    runOnUiThread(() -> {
                        confirmEndPoint(p);
                        if (returnToPlanner) {
                            plannerSelectionPending = false;
                            showFeatureScreen("route_planner");
                        }
                    });
                    return true;
                }
            }
            return false;
        }
    }

    private void initMap() {
        File mapFile = new File(getExternalFilesDir(null), "hyderabad.map");
        if (!mapFile.exists()) {
            Log.e(TAG, "hyderabad.map not found at " + mapFile.getAbsolutePath());
            Toast.makeText(this, "Map file (hyderabad.map) missing!", Toast.LENGTH_LONG).show();
            return;
        }

        vtmMap = binding.mapView.map();

        MapFileTileSource tileSource = new MapFileTileSource();
        tileSource.setMapFile(mapFile.getAbsolutePath());

        VectorTileLayer tileLayer = vtmMap.setBaseMap(tileSource);
        vtmMap.setTheme((org.oscim.theme.ThemeFile) VtmThemes.OSMARENDER);
        
        vtmMap.layers().add(new BuildingLayer(vtmMap, tileLayer));
        vtmMap.layers().add(new LabelLayer(vtmMap, tileLayer));

        vtmMap.setMapPosition(20.0, 78.0, 1 << 1);
        animateSpaceToEarthLanding();

        vtmMap.layers().add(new TouchLayer(vtmMap));
        
        android.graphics.drawable.Drawable drawable = ContextCompat.getDrawable(this, android.R.drawable.ic_menu_mylocation);
        if (drawable != null) {
            MarkerSymbol defaultSymbol = AndroidGraphics.makeMarker(drawable, org.oscim.layers.marker.MarkerSymbol.HotspotPlace.CENTER);
            markersLayer = new ItemizedLayer(vtmMap, defaultSymbol);
            vtmMap.layers().add(markersLayer);
        }

        startNavigationEngine();
        setupIksVisuals();
    }

    private void animateSpaceToEarthLanding() {
        if (vtmMap == null) return;

        final double fromLat = 20.0;
        final double fromLon = 78.0;
        final double toLat = 17.3850;
        final double toLon = 78.4867;
        ValueAnimator landing = ValueAnimator.ofFloat(0f, 1f);
        landing.setDuration(2200);
        landing.setInterpolator(new DecelerateInterpolator());
        landing.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            double lat = fromLat + ((toLat - fromLat) * t);
            double lon = fromLon + ((toLon - fromLon) * t);
            int zoom = Math.max(1, Math.min(15, Math.round(1 + (14 * t))));
            vtmMap.setMapPosition(lat, lon, 1 << zoom);
            vtmMap.updateMap(true);
        });
        landing.start();
    }

    private void startNavigationEngine() {
        if (isInitialized) return;
        runOnUiThread(() -> binding.locatingOverlay.setVisibility(View.VISIBLE));

        routingManager = new RoutingManager(this);
        routingManager.initializeOfflineEngine(
                (progress, stage) -> runOnUiThread(() -> {
                    binding.initProgressBar.setProgress(progress);
                    binding.tvInitStatus.setText(stage + ": " + progress + "%");
                }),
                () -> runOnUiThread(() -> {
                    isInitialized = true;
                    Log.d(TAG, "GraphHopper engine ready; isReady=" + routingManager.isReady());
                    refreshDashboardState();
                    refreshRoutePlannerScreen();
                    binding.locatingOverlay.setVisibility(View.GONE);
                    Toast.makeText(this, "Navigation Ready", Toast.LENGTH_SHORT).show();
                    if (startPoint != null && endPoint != null) {
                        Log.d(TAG, "Both points set after engine ready; starting route calc: start=("
                                + startPoint.getLatitude() + "," + startPoint.getLongitude() + ") end=("
                                + endPoint.getLatitude() + "," + endPoint.getLongitude() + ")");
                        calcThreePaths();
                    }
                }),
                () -> runOnUiThread(() -> {
                    binding.locatingOverlay.setVisibility(View.GONE);
                    Toast.makeText(this, "Engine Load Failed.", Toast.LENGTH_LONG).show();
                })
        );
    }

    private void setupIksVisuals() {
        TowerRepository repository = TowerRepository.getInstance();
        repository.loadTowersAsync(this, () -> {
            runOnUiThread(() -> {
                if (vtmMap == null) return;
                siddhantaWeighting = new SiddhantaWeighting(siddhantaCalculator, repository);

                android.graphics.drawable.Drawable drawable = ContextCompat.getDrawable(this, android.R.drawable.ic_menu_mylocation);
                if (drawable != null) {
                    androidx.core.graphics.drawable.DrawableCompat.setTint(drawable, Color.parseColor("#FF9933"));
                    MarkerSymbol symbol = AndroidGraphics.makeMarker(drawable, org.oscim.layers.marker.MarkerSymbol.HotspotPlace.CENTER);
                    towersLayer = new ItemizedLayer(vtmMap, symbol);

                    for (org.mapsforge.core.model.LatLong tower : repository.getAllTowerLocations()) {
                        MarkerItem item = new MarkerItem("Tower", "", new GeoPoint(tower.latitude, tower.longitude));
                        towersLayer.addItem(item);
                    }
                    vtmMap.layers().add(towersLayer);
                    vtmMap.updateMap(true);
                }
                binding.locatingOverlay.setVisibility(View.GONE);
            });
        });
    }

    private android.graphics.Bitmap createSleekMarker(int color) {
        int size = 176;
        int center = size / 2;
        int centerRadius = 25;

        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setAntiAlias(true);

        // Shadow
        paint.setColor(0x44000000);
        canvas.drawCircle(center, center + 24, 38, paint);

        // Marker Body (Large Pin)
        paint.setColor(color);
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(center, size);
        path.lineTo(center - 48, center);
        path.arcTo(new android.graphics.RectF(center - 58, center - 58, center + 58, center + 58), 180, 180);
        path.lineTo(center, size);
        path.close();
        canvas.drawPath(path, paint);

        // White Center Dot
        paint.setColor(android.graphics.Color.WHITE);
        canvas.drawCircle(center, center, centerRadius, paint);

        // Border
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setStrokeWidth(5);
        paint.setColor(0x88FFFFFF);
        canvas.drawCircle(center, center, 58, paint);

        return bitmap;
    }

    private void setupMarkers() {
        if (vtmMap == null) return;

        startNeedleBitmap = createSleekMarker(COLOR_EMERALD);
        endNeedleBitmap = createSleekMarker(COLOR_RUBY);

        startNeedleSymbol = new MarkerSymbol((org.oscim.backend.canvas.Bitmap) new AndroidBitmap(startNeedleBitmap), org.oscim.layers.marker.MarkerSymbol.HotspotPlace.BOTTOM_CENTER);
        endNeedleSymbol = new MarkerSymbol((org.oscim.backend.canvas.Bitmap) new AndroidBitmap(endNeedleBitmap), org.oscim.layers.marker.MarkerSymbol.HotspotPlace.BOTTOM_CENTER);

        needleLayer = new ItemizedLayer(vtmMap, startNeedleSymbol);
        vtmMap.layers().add(needleLayer);

        if (markersLayer == null) {
            markersLayer = new ItemizedLayer(vtmMap, startNeedleSymbol);
            vtmMap.layers().add(markersLayer);
        }
    }

    private void handleStartButtonClick() {
        if (mapSelectionMode == MapSelectionMode.NONE || mapSelectionMode == MapSelectionMode.LOCKED_END || mapSelectionMode == MapSelectionMode.LOCKED_START) {
            mapSelectionMode = MapSelectionMode.SETTING_START;
            binding.sectionStart.setBackgroundColor(0x202ECC71);
            binding.sectionEnd.setBackgroundColor(Color.TRANSPARENT);
            showTempMarker(true);
            Toast.makeText(this, "Tap on map to set Start", Toast.LENGTH_SHORT).show();
        } else if (mapSelectionMode == MapSelectionMode.SETTING_START) {
            confirmStartPoint(null);
        }
    }

    private void handleEndButtonClick() {
        if (mapSelectionMode == MapSelectionMode.NONE || mapSelectionMode == MapSelectionMode.LOCKED_START || mapSelectionMode == MapSelectionMode.LOCKED_END) {
            mapSelectionMode = MapSelectionMode.SETTING_END;
            binding.sectionEnd.setBackgroundColor(0x20E74C3C);
            binding.sectionStart.setBackgroundColor(Color.TRANSPARENT);
            showTempMarker(false);
            Toast.makeText(this, "Tap on map to set End", Toast.LENGTH_SHORT).show();
        } else if (mapSelectionMode == MapSelectionMode.SETTING_END) {
            confirmEndPoint(null);
        }
    }

    private void showTempMarker(boolean isStart) {
        if (vtmMap == null || needleLayer == null) return;

        needleLayer.removeAllItems();

        MapPosition pos = new MapPosition();
        vtmMap.viewport().getMapPosition(pos);
        GeoPoint mapCenter = pos.getGeoPoint();

        if (isStart) {
            tempStartMarker = new MarkerItem("TempStart", "", mapCenter);
            tempStartMarker.setMarker(startNeedleSymbol);
            needleLayer.addItem(tempStartMarker);
        } else {
            tempEndMarker = new MarkerItem("TempEnd", "", mapCenter);
            tempEndMarker.setMarker(endNeedleSymbol);
            needleLayer.addItem(tempEndMarker);
        }

        vtmMap.updateMap(true);
    }

    private void onMapDrag(GeoPoint point) {
        if (point == null || needleLayer == null) return;

        if (mapSelectionMode == MapSelectionMode.SETTING_START && tempStartMarker != null) {
            tempStartMarker.geoPoint = point;
            vtmMap.updateMap(true);
        } else if (mapSelectionMode == MapSelectionMode.SETTING_END && tempEndMarker != null) {
            tempEndMarker.geoPoint = point;
            vtmMap.updateMap(true);
        }
    }

    private void confirmStartPoint(GeoPoint point) {
        if (mapSelectionMode != MapSelectionMode.SETTING_START && mapSelectionMode != MapSelectionMode.LOCKED_START) return;
        if (vtmMap == null || markersLayer == null) return;

        if (point == null && tempStartMarker != null) {
            point = tempStartMarker.geoPoint;
        }

        if (point == null) return;

        startPoint = point;

        if (startMarker != null) {
            markersLayer.removeItem(startMarker);
        }
        startMarker = new MarkerItem("Start", "", point);
        startMarker.setMarker(startNeedleSymbol);
        markersLayer.addItem(startMarker);

        if (tempStartMarker != null) {
            needleLayer.removeItem(tempStartMarker);
            tempStartMarker = null;
        }

        mapSelectionMode = MapSelectionMode.LOCKED_START;
        binding.sectionStart.setBackgroundColor(0x402ECC71);

        vtmMap.updateMap(true);
        getNearestLandmark(point);

        if (endPoint != null) {
            calcThreePaths();
        }
        refreshRoutePlannerScreen();
        checkNavigationReady();
    }

    private void confirmEndPoint(GeoPoint point) {
        if (mapSelectionMode != MapSelectionMode.SETTING_END && mapSelectionMode != MapSelectionMode.LOCKED_END) return;
        if (vtmMap == null || markersLayer == null) return;

        if (point == null && tempEndMarker != null) {
            point = tempEndMarker.geoPoint;
        }

        if (point == null) return;

        endPoint = point;

        if (endMarker != null) {
            markersLayer.removeItem(endMarker);
        }
        endMarker = new MarkerItem("End", "", point);
        endMarker.setMarker(endNeedleSymbol);
        markersLayer.addItem(endMarker);

        if (needleLayer != null && tempEndMarker != null) {
            needleLayer.removeItem(tempEndMarker);
            tempEndMarker = null;
        }

        mapSelectionMode = MapSelectionMode.LOCKED_END;
        binding.sectionEnd.setBackgroundColor(0x40E74C3C);

        vtmMap.updateMap(true);
        checkNavigationReady();

        if (startPoint != null) {
            calcThreePaths();
        }
        refreshRoutePlannerScreen();
    }
    private void focusRouteCard(View activeCard) {
        binding.cardRouteSaffron.setAlpha(activeCard == binding.cardRouteSaffron ? 1f : 0.4f);
        binding.cardRouteBlue.setAlpha(activeCard == binding.cardRouteBlue ? 1f : 0.4f);
        binding.cardRouteGrey.setAlpha(activeCard == binding.cardRouteGrey ? 1f : 0.4f);

        if (activeCard == binding.cardRouteSaffron) {
            routePointList = saffronPoints;
            selectedRouteIndex = 0;
        } else if (activeCard == binding.cardRouteBlue) {
            routePointList = bluePoints;
            selectedRouteIndex = 1;
        } else if (activeCard == binding.cardRouteGrey) {
            routePointList = greyPoints;
            selectedRouteIndex = 2;
        }

        renderStaticRoutes(activeCard);
        if (routePointList != null && routePointList.size() > 1) {
            binding.btnStartNavigationTrigger.setVisibility(View.VISIBLE);
        }
        refreshRoutePlannerScreen();
        refreshLiveNavigationScreen();
    }
    private void calcThreePaths() {
        Log.d(TAG, "calcThreePaths: routingManager=" + (routingManager != null ? routingManager.isReady() : null)
                + " startPoint=" + startPoint + " endPoint=" + endPoint);
        if (routingManager == null || !routingManager.isReady() || startPoint == null || endPoint == null) return;

        Log.d(TAG, "calcThreePaths: requesting routes start=(" + startPoint.getLatitude() + "," + startPoint.getLongitude()
                + ") end=(" + endPoint.getLatitude() + "," + endPoint.getLongitude() + ")");

        new Thread(() -> {
            GHResponse resMain = routingManager.calculateAuspiciousRoute(
                    startPoint.getLatitude(), startPoint.getLongitude(),
                    endPoint.getLatitude(), endPoint.getLongitude());

            GHResponse resAlt = routingManager.calculateAlternatives(
                    startPoint.getLatitude(), startPoint.getLongitude(),
                    endPoint.getLatitude(), endPoint.getLongitude());

            if (resMain != null && resMain.hasErrors()) {
                Log.e(TAG, "GraphHopper main route errors: " + resMain.getErrors());
            }
            if (resAlt != null && resAlt.hasErrors()) {
                Log.e(TAG, "GraphHopper alternative route errors: " + resAlt.getErrors());
            }

            runOnUiThread(() -> {
                boolean anyRoute = false;
                if (resMain != null && !resMain.hasErrors()) {
                    anyRoute = true;
                    saffronPoints = resMain.getBest().getPoints();
                    double dist = resMain.getBest().getDistance() / 1000.0;
                    long time = resMain.getBest().getTime() / 60000;
                    ResponsePath shortestPath = resMain.getBest();
                    ResponsePath siddhantaPath = chooseSiddhantaPath(resMain, resAlt);
                    saffronPoints = siddhantaPath.getPoints();
                    bluePoints = shortestPath.getPoints();
                    dist = siddhantaPath.getDistance() / 1000.0;
                    time = siddhantaPath.getTime() / 60000;
                    Log.d(TAG, "Main route success: dist=" + dist + " km time=" + time + " min points=" + saffronPoints.size());
                    binding.tvSaffronEta.setText(time + " min • " + String.format(Locale.US, "%.1f", dist) + " km");
                }

                if (resAlt != null && !resAlt.hasErrors() && resAlt.getAll().size() >= 1) {
                    anyRoute = true;
                    ResponsePath path2 = resAlt.getAll().size() > 1 ? resAlt.getAll().get(1) : resAlt.getBest();
                    ResponsePath path3 = resAlt.getAll().size() > 2 ? resAlt.getAll().get(2) : path2;

                    bluePoints = path2.getPoints();
                    double distB = path2.getDistance() / 1000.0;
                    long timeB = path2.getTime() / 60000;
                    Log.d(TAG, "Alt route path2 success: dist=" + distB + " km time=" + timeB + " min points="
                            + path2.getPoints().size());
                    binding.tvBlueEta.setText(timeB + " min • " + String.format(Locale.US, "%.1f", distB) + " km");

                    greyPoints = path3.getPoints();
                    double distG = path3.getDistance() / 1000.0;
                    long timeG = path3.getTime() / 60000;
                    Log.d(TAG, "Alt route path3 success: dist=" + distG + " km time=" + timeG + " min points="
                            + path3.getPoints().size());
                    binding.tvGreyEta.setText(timeG + " min • " + String.format(Locale.US, "%.1f", distG) + " km");
                } else if (anyRoute) {
                    bluePoints = saffronPoints;
                    greyPoints = saffronPoints;
                    binding.tvBlueEta.setText(binding.tvSaffronEta.getText());
                    binding.tvGreyEta.setText(binding.tvSaffronEta.getText());
                }

                if (anyRoute) {
                    if (saffronPoints != null && saffronPoints.size() > 1) {
                        routePointList = saffronPoints;
                        selectedRouteIndex = 0;
                        renderStaticRoutes(binding.cardRouteSaffron);
                    }
                    binding.routeCardsContainer.setVisibility(View.VISIBLE);
                    binding.btnStartNavigationTrigger.setVisibility(View.GONE);
                    animateNavigationEntrance();
                    refreshRoutePlannerScreen();
                    refreshLiveNavigationScreen();
                } else {
                    binding.routeCardsContainer.setVisibility(View.GONE);
                    Toast.makeText(this, "No route found between selected points", Toast.LENGTH_LONG).show();
                    Log.d(TAG, "No valid route; routeCardsContainer hidden");
                }
            });

        }).start();
    }

    private ResponsePath chooseSiddhantaPath(GHResponse mainResponse, GHResponse alternativeResponse) {
        ResponsePath best = mainResponse.getBest();
        double bestScore = calculateSiddhantaScore(best.getPoints());

        if (alternativeResponse != null && !alternativeResponse.hasErrors()) {
            for (ResponsePath candidate : alternativeResponse.getAll()) {
                double candidateScore = calculateSiddhantaScore(candidate.getPoints());
                if (candidateScore < bestScore) {
                    bestScore = candidateScore;
                    best = candidate;
                }
            }
        }

        return best;
    }

    private double calculateSiddhantaScore(PointList points) {
        if (points == null || points.size() < 2) return Double.MAX_VALUE;
        double cost = 0.0;
        for (int i = 1; i < points.size(); i++) {
            GeoPoint from = new GeoPoint(points.getLat(i - 1), points.getLon(i - 1));
            GeoPoint to = new GeoPoint(points.getLat(i), points.getLon(i));
            double meters = SiddhantaWeighting.haversineMeters(
                    from.getLatitude(), from.getLongitude(),
                    to.getLatitude(), to.getLongitude());
            cost += siddhantaWeighting != null
                    ? siddhantaWeighting.applyCostReward(meters, from, to)
                    : meters;
        }
        return cost;
    }

    private void renderStaticRoutes(View activeCard) {
        if (vtmMap == null) return;
        if (saffronLayer != null) vtmMap.layers().remove(saffronLayer);
        if (saffronGlowLayer != null) vtmMap.layers().remove(saffronGlowLayer);
        if (blueLayer != null) vtmMap.layers().remove(blueLayer);
        if (greyLayer != null) vtmMap.layers().remove(greyLayer);

        int colorS = 0xFFFF9933;
        int colorB = activeCard == binding.cardRouteBlue ? 0xFF457B9D : 0xFF9AB8CC;
        int colorG = activeCard == binding.cardRouteGrey ? 0xFF8E8E93 : 0xFFC9C9CE;

        greyLayer = new PathLayer(vtmMap, new LineStyle(colorG, 6f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        blueLayer = new PathLayer(vtmMap, new LineStyle(colorB, 6f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        saffronGlowLayer = new PathLayer(vtmMap, new LineStyle(0xFFFFC266, 20f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        saffronLayer = new PathLayer(vtmMap, new LineStyle(colorS, 12f, org.oscim.backend.canvas.Paint.Cap.ROUND));

        if (greyPoints != null) for (int i = 0; i < greyPoints.size(); i++) greyLayer.addPoint(new GeoPoint(greyPoints.getLat(i), greyPoints.getLon(i)));
        if (bluePoints != null) for (int i = 0; i < bluePoints.size(); i++) blueLayer.addPoint(new GeoPoint(bluePoints.getLat(i), bluePoints.getLon(i)));
        if (saffronPoints != null) {
            for (int i = 0; i < saffronPoints.size(); i++) {
                GeoPoint point = new GeoPoint(saffronPoints.getLat(i), saffronPoints.getLon(i));
                saffronGlowLayer.addPoint(point);
                saffronLayer.addPoint(point);
            }
        }

        vtmMap.layers().add(greyLayer);
        vtmMap.layers().add(blueLayer);
        vtmMap.layers().add(saffronGlowLayer);
        vtmMap.layers().add(saffronLayer);
        vtmMap.updateMap(true);
    }

    private void animatePolylineDrawing() {
        if (vtmMap == null) return;
        if (saffronLayer != null) vtmMap.layers().remove(saffronLayer);
        if (saffronGlowLayer != null) vtmMap.layers().remove(saffronGlowLayer);
        if (blueLayer != null) vtmMap.layers().remove(blueLayer);
        if (greyLayer != null) vtmMap.layers().remove(greyLayer);

        // Always use full opacity during active animation
        greyLayer = new PathLayer(vtmMap, new LineStyle(0xFF8E8E93, 6f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        blueLayer = new PathLayer(vtmMap, new LineStyle(0xFF457B9D, 6f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        saffronGlowLayer = new PathLayer(vtmMap, new LineStyle(0xFFFFC266, 20f, org.oscim.backend.canvas.Paint.Cap.ROUND));
        saffronLayer = new PathLayer(vtmMap, new LineStyle(0xFFFF9933, 12f, org.oscim.backend.canvas.Paint.Cap.ROUND));

        vtmMap.layers().add(greyLayer);
        vtmMap.layers().add(blueLayer);
        vtmMap.layers().add(saffronGlowLayer);
        vtmMap.layers().add(saffronLayer);

        new Thread(() -> {
            int maxPoints = Math.max(
                saffronPoints != null ? saffronPoints.size() : 0,
                Math.max(bluePoints != null ? bluePoints.size() : 0, greyPoints != null ? greyPoints.size() : 0)
            );
            
            for (int i = 0; i < maxPoints; i++) {
                final int idx = i;
                if (greyPoints != null && idx < greyPoints.size()) greyLayer.addPoint(new GeoPoint(greyPoints.getLat(idx), greyPoints.getLon(idx)));
                if (bluePoints != null && idx < bluePoints.size()) blueLayer.addPoint(new GeoPoint(bluePoints.getLat(idx), bluePoints.getLon(idx)));
                if (saffronPoints != null && idx < saffronPoints.size()) {
                    GeoPoint point = new GeoPoint(saffronPoints.getLat(idx), saffronPoints.getLon(idx));
                    saffronGlowLayer.addPoint(point);
                    saffronLayer.addPoint(point);
                }
                
                runOnUiThread(() -> vtmMap.updateMap(true));
                try { Thread.sleep(10); } catch (InterruptedException e) {}
            }
        }).start();
    }

    private void animateNavigationEntrance() {
        // Focus map on route
        if (startPoint != null && endPoint != null) {
            double centerLat = (startPoint.getLatitude() + endPoint.getLatitude()) / 2.0;
            double centerLon = (startPoint.getLongitude() + endPoint.getLongitude()) / 2.0;
            vtmMap.animator().animateTo(new GeoPoint(centerLat, centerLon));
        }
    }

    private void renderRouteOnMap(PointList points) {
        if (vtmMap == null) return;
        
        if (routeLayer != null) {
            vtmMap.layers().remove(routeLayer);
        }

        LineStyle style = new LineStyle(0xFFFF9933, 8f, org.oscim.backend.canvas.Paint.Cap.ROUND);

        routeLayer = new PathLayer(vtmMap, style);
        for (int i = 0; i < points.size(); i++) {
            routeLayer.addPoint(new GeoPoint(points.getLat(i), points.getLon(i)));
        }

        vtmMap.layers().add(routeLayer);
        vtmMap.updateMap(true);
    }

    private final android.os.Handler animationHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable animationRunnable = new Runnable() {
        @Override
        public void run() {
            updateGhati();
            refreshCompassAndCalibrationScreens();
            if (isNavigating && routePointList != null && pdrRouteIndex < routePointList.size()) {
                double lon = routePointList.getLon(pdrRouteIndex);
                updateDesantara(lon);
                checkDishaShoola(currentBearing);
            }
            if (isARMode) {
                updateArStats();
            }
            animationHandler.postDelayed(this, 1000);
        }
    };

    private void updateArStats() {
        SuryaSiddhantaCalc.SunPosition sun = SuryaSiddhantaCalc.getSunPosition(currentLat, currentLon);
        
        // Solar Altitude String
        int deg = (int) sun.altitude;
        int min = (int) ((sun.altitude - deg) * 60);
        String altStr = String.format(Locale.US, "ALT: %d° %02d'", deg, Math.abs(min));
        binding.tvSolarAlt.setText(altStr);
        
        // Shadow Length (Shanku Chaya) - 12 unit Gnomon
        double chaya = 12.0 / Math.tan(Math.toRadians(Math.max(0.1, sun.altitude)));
        String chayaStr = String.format(Locale.US, "CHAYA: %.2f SH", chaya);
        binding.tvShadowLength.setText(chayaStr);
        
        // Ghati/Vighati (Reuse existing method value)
        binding.tvArGhati.setText(binding.tvHeaderGhati.getText());
        
        binding.arOverlayView.updatePosition(currentLat, currentLon);
    }

    private void setupInteraction() {
        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        View drawerButton = findViewById(R.id.btnOpenDrawer);
        if (drawerLayout != null && drawerButton != null) {
            drawerButton.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        }

        binding.btnSheetStartNavigation.setOnClickListener(v -> {
            if (startPoint != null && endPoint != null) {
                startNavigation();
            } else {
                Toast.makeText(this, "Set start and end points first", Toast.LENGTH_SHORT).show();
            }
        });

        binding.sectionStart.setOnClickListener(v -> handleStartButtonClick());
        binding.sectionEnd.setOnClickListener(v -> handleEndButtonClick());

        binding.btnArMode.setOnClickListener(v -> toggleArMode());
        binding.btnMyLocation.setOnClickListener(v -> onMyLocationClick());

        binding.btnStartNavigationTrigger.setOnClickListener(v -> {
            startNavigation();
        });

        String[] modes = new String[]{
                "Recent: Charminar",
                "Recent: Golconda Fort",
                "Popular: Birla Mandir",
                "Popular: Salar Jung Museum",
                "Siddhantanav (Auspicious/Tower-Preferred)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, modes);
        binding.modeDropdown.setAdapter(adapter);
        binding.modeDropdown.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            isSiddhantaMode = selected.contains("Siddhāntanav");
            if (startPoint != null && endPoint != null) {
                calcThreePaths();
            }
        });

        binding.cardRouteSaffron.setOnClickListener(v -> focusRouteCard(binding.cardRouteSaffron));
        binding.cardRouteBlue.setOnClickListener(v -> focusRouteCard(binding.cardRouteBlue));
        binding.cardRouteGrey.setOnClickListener(v -> focusRouteCard(binding.cardRouteGrey));

        binding.btnLockSun.setOnClickListener(v -> startSunLock());
        binding.btnRecordHeading.setOnClickListener(v -> recordHeadingTest());
        binding.btnRecordDistance.setOnClickListener(v -> toggleStepMonitoring());
        binding.btnRecordSetup.setOnClickListener(v -> recordSetupDetails());
        binding.cbFixedOffset.setOnCheckedChangeListener((button, checked) -> {
            if (synchronizingHeadingControl) return;
            if (checked) {
                setHeadingMode(HeadingMode.FIXED_185);
            } else if (headingMode == HeadingMode.FIXED_185) {
                setHeadingMode(calibrator.isValid(System.currentTimeMillis())
                        ? HeadingMode.SUN_CALIBRATED : HeadingMode.RAW);
            }
            binding.tvCalibResult.setText("Offset mode: " + getHeadingModeLabel());
        });
    }

    private void toggleArMode() {
        isARMode = !isARMode;

        if (isARMode) {
            // Visual Transition (Dim & Glow)
            ValueAnimator mapDimmer = ValueAnimator.ofFloat(1f, 0.2f);
            mapDimmer.setDuration(600);
            mapDimmer.addUpdateListener(animation -> {
                float alpha = (float) animation.getAnimatedValue();
                binding.mapView.setAlpha(alpha);
            });
            mapDimmer.start();

            binding.previewView.setVisibility(View.VISIBLE);
            binding.previewView.setAlpha(0f);
            binding.previewView.animate().alpha(1f).setDuration(800).start();

            binding.arFilter.setVisibility(View.VISIBLE);
            binding.arOverlayView.setVisibility(View.VISIBLE);
            binding.drigGanitaCard.setVisibility(View.VISIBLE);

            // Slide in animation for telemetry
            binding.drigGanitaCard.setTranslationX(-500f);
            binding.drigGanitaCard.animate()
                    .translationX(0)
                    .setDuration(500)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();

            startCamera();
        } else {
            ValueAnimator mapRestorer = ValueAnimator.ofFloat(0.2f, 1f);
            mapRestorer.setDuration(600);
            mapRestorer.addUpdateListener(animation -> {
                float alpha = (float) animation.getAnimatedValue();
                binding.mapView.setAlpha(alpha);
            });
            mapRestorer.start();

            binding.previewView.animate().alpha(0f).setDuration(400).withEndAction(() -> {
                binding.previewView.setVisibility(View.GONE);
                binding.arFilter.setVisibility(View.GONE);
                binding.arOverlayView.setVisibility(View.GONE);
                binding.drigGanitaCard.setVisibility(View.GONE);
            }).start();
        }
    }

    private void getNearestLandmark(GeoPoint currentPos) {
        if (currentPos == null) return;
        
        TowerRepository repository = TowerRepository.getInstance();
        if (!repository.isLoaded()) {
            runOnUiThread(() -> binding.tvNearestLandmark.setText("Nearest Vedic Landmark: Database Loading..."));
            return;
        }

        String nearestInfo = repository.getNearestTower(currentPos.getLatitude(), currentPos.getLongitude());
        runOnUiThread(() -> binding.tvNearestLandmark.setText("Nearest Vedic Landmark: " + nearestInfo));
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        float[] results = new float[1];
        android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, results);
        return results[0] / 1000.0; // km
    }

    private void checkNavigationReady() {
        binding.btnStartNavigationTrigger.setVisibility(View.GONE);
    }

    private void setStartPoint(GeoPoint point) {
        startPoint = point;
        if (markersLayer == null) return;
        if (startMarker != null) markersLayer.removeItem(startMarker);
        startMarker = new MarkerItem("Start", "", point);
        startMarker.setMarker(startNeedleSymbol);
        markersLayer.addItem(startMarker);
        vtmMap.updateMap(true);
        mapSelectionMode = MapSelectionMode.LOCKED_START;
        binding.sectionStart.setBackgroundColor(0x402ECC71);
        getNearestLandmark(point);
        checkNavigationReady();
        if (endPoint != null) calcThreePaths();
    }

    private void setEndPoint(GeoPoint point) {
        endPoint = point;
        if (markersLayer == null) return;
        if (endMarker != null) markersLayer.removeItem(endMarker);
        endMarker = new MarkerItem("End", "", point);
        endMarker.setMarker(endNeedleSymbol);
        markersLayer.addItem(endMarker);
        vtmMap.updateMap(true);
        mapSelectionMode = MapSelectionMode.LOCKED_END;
        binding.sectionEnd.setBackgroundColor(0x40E74C3C);
        checkNavigationReady();
        if (startPoint != null) {
            calcThreePaths();
        }
    }

    void startNavigation() {
        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "Set start and end points first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (routePointList == null || routePointList.size() < 2) {
            Toast.makeText(this, R.string.route_calculate_before_start, Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            activityRecognitionPermissionRequest.launch(android.Manifest.permission.ACTIVITY_RECOGNITION);
            return;
        }
        isNavigating = true;
        isNavigationPaused = false;
        pdrRouteIndex = 0;
        
        if (markersLayer != null) {
            if (navPointer != null) markersLayer.removeItem(navPointer);
            navPointer = new MarkerItem("Nav", "", startPoint);
            markersLayer.addItem(navPointer);
            vtmMap.updateMap(true);
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
        if (stepDetectorSensor != null) {
            sensorManager.registerListener(sensorListener, stepDetectorSensor, SensorManager.SENSOR_DELAY_FASTEST);
        }
        showFeatureScreen("navigation");
        refreshLiveNavigationScreen();
        refreshCompassAndCalibrationScreens();
    }

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                float[] rotationMatrix = new float[9];
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                float[] orientation = new float[3];
                SensorManager.getOrientation(rotationMatrix, orientation);
                
                float rawAzimuth = (float) Math.toDegrees(orientation[0]);
                rawAzimuth = (rawAzimuth + 360) % 360;
                lastRawAzimuth = rawAzimuth;
                hasHeadingReading = true;

                // Rear-camera aim is derived centrally; walking heading remains flat-phone azimuth.
                if (calibrating && System.currentTimeMillis() < calibrateEndTime) {
                    SolarHeadingCalibrator.CameraAim aim = calibrator.addCameraSample(rotationMatrix);
                    latestCameraAzimuth = aim.azimuthDeg;
                    latestCameraElevation = aim.elevationDeg;
                    calibrationSampleCount = calibrator.getSampleCount();

                    // Live sun position while aiming
                    long now = System.currentTimeMillis();
                    double calLat = startPoint != null ? startPoint.getLatitude() : CHARMINAR.getLatitude();
                    double calLon = startPoint != null ? startPoint.getLongitude() : CHARMINAR.getLongitude();
                    SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(now, calLat, calLon);
                    double spread = calibrator.getSampleSpreadDeg();
                    runOnUiThread(() -> binding.tvCalibResult.setText(
                            getString(R.string.sun_calibrating_live,
                                    String.format(Locale.US, "%.1f°", aim.azimuthDeg),
                                    String.format(Locale.US, "%.1f°", aim.elevationDeg),
                                    sun.azimuthDeg, sun.altitudeDeg, calibrationSampleCount,
                                    String.format(Locale.US, "%.2f°", spread))));
                    Log.d("IKS_NAV", "sunLock cameraAz=" + String.format(Locale.US, "%.2f", aim.azimuthDeg)
                            + " cameraElev=" + String.format(Locale.US, "%.2f", aim.elevationDeg)
                            + " sunAz=" + String.format(Locale.US, "%.2f", sun.azimuthDeg)
                            + " sunAlt=" + String.format(Locale.US, "%.2f", sun.altitudeDeg)
                            + " samples=" + calibrationSampleCount
                            + " spread=" + String.format(Locale.US, "%.2f", spread));
                }
                currentBearing = applySelectedHeading(rawAzimuth, System.currentTimeMillis());
                
                if (isNavigating && navPointer != null) {
                    navPointer.setRotation(currentBearing);
                    vtmMap.updateMap(true);
                }

                if (isARMode) {
                    binding.arOverlayView.updateRotation(currentBearing, (float)Math.toDegrees(orientation[1]), (float)Math.toDegrees(orientation[2]));
                    binding.arOverlayView.updatePosition(currentLat, currentLon);
                }
                refreshLiveNavigationScreen();
                refreshCompassAndCalibrationScreens();
            } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
                handleStep();
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private void handleStep() {
        if (stepMonitoring) {
            distanceTestSteps++;
            runOnUiThread(this::refreshFeatureScreen);
        }
        if (isNavigationPaused) return;
        stepCount++;
        runOnUiThread(() -> binding.tvHoloSteps.setText("STEPS: " + stepCount));
        refreshLiveNavigationScreen();
        refreshFeatureScreen();

        if (!isNavigating || routePointList == null || pdrRouteIndex >= routePointList.size() - 1) return;
        pdrRouteIndex++;
        
        GeoPoint nextPos = new GeoPoint(routePointList.getLat(pdrRouteIndex), routePointList.getLon(pdrRouteIndex));
        runOnUiThread(() -> {
            if (navPointer != null && markersLayer != null) {
                navPointer.geoPoint = nextPos;
                vtmMap.updateMap(true);
            }
            vtmMap.animator().animateTo(nextPos);
            binding.tvHoloSteps.setText("STEPS: " + stepCount);
            refreshLiveNavigationScreen();
        });
    }

    boolean isNavigationActive() {
        return isNavigating;
    }

    boolean isNavigationPaused() {
        return isNavigationPaused;
    }

    int getStepCount() {
        return stepCount;
    }

    boolean isStepMonitoring() {
        return stepMonitoring;
    }

    boolean hasStepDetector() {
        return stepDetectorSensor != null;
    }

    void toggleStepMonitoring() {
        if (stepMonitoring) {
            boolean wasStrideCalibration = calibratingStride;
            double knownDistanceM = pendingStrideCalibrationDistanceM;
            stopStepMonitoring();
            if (wasStrideCalibration) {
                finishStrideCalibration(knownDistanceM);
            } else {
                recordDistanceTrial();
            }
            return;
        }
        calibratingStride = false;
        pendingStrideCalibrationDistanceM = 0;
        requestStepMonitoring();
    }

    boolean isCalibratingStride() {
        return calibratingStride;
    }

    void startStrideCalibrationFromScreen() {
        if (stepMonitoring) {
            Toast.makeText(this, R.string.stride_calibration_stop_first, Toast.LENGTH_SHORT).show();
            return;
        }
        if (stepDetectorSensor == null) {
            Toast.makeText(this, "This device has no step-detector sensor.", Toast.LENGTH_LONG).show();
            return;
        }
        EditText knownDistance = new EditText(this);
        knownDistance.setHint(R.string.stride_calibration_known_distance);
        knownDistance.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.stride_calibration_title)
                .setView(knownDistance)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.stride_calibration_begin, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String text = knownDistance.getText().toString().trim();
                    double distance;
                    try {
                        distance = Double.parseDouble(text);
                    } catch (NumberFormatException e) {
                        knownDistance.setError(getString(R.string.distance_trial_invalid_distance));
                        return;
                    }
                    if (Double.isNaN(distance) || Double.isInfinite(distance) || distance <= 0) {
                        knownDistance.setError(getString(R.string.distance_trial_invalid_distance));
                        return;
                    }
                    calibratingStride = true;
                    pendingStrideCalibrationDistanceM = distance;
                    requestStepMonitoring();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void requestStepMonitoring() {
        if (stepDetectorSensor == null) {
            calibratingStride = false;
            pendingStrideCalibrationDistanceM = 0;
            Toast.makeText(this, "This device has no step-detector sensor.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            stepCounterPermissionRequest.launch(android.Manifest.permission.ACTIVITY_RECOGNITION);
            return;
        }
        startStepMonitoring();
    }

    private void startStepMonitoring() {
        if (stepDetectorSensor == null || stepMonitoring) return;
        distanceTestSteps = 0;
        sensorManager.registerListener(sensorListener, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI);
        stepMonitoring = true;
        refreshDistanceTestButton();
        refreshFeatureScreen();
    }

    private void stopStepMonitoring() {
        if (!stepMonitoring) return;
        if (!isNavigating) {
            sensorManager.unregisterListener(sensorListener, stepDetectorSensor);
        }
        stepMonitoring = false;
        refreshDistanceTestButton();
        refreshFeatureScreen();
    }

    private void refreshDistanceTestButton() {
        if (binding == null) return;
        int label = !stepMonitoring ? R.string.step_start
                : calibratingStride ? R.string.step_stop_stride : R.string.step_stop;
        binding.btnRecordDistance.setText(label);
    }

    void stopStepMonitoringFromScreen() {
        stopStepMonitoring();
        if (calibratingStride) {
            calibratingStride = false;
            pendingStrideCalibrationDistanceM = 0;
            refreshDistanceTestButton();
        }
    }

    String getStepCounterSummary() {
        String sensor = hasStepDetector() ? "Hardware step detector available" : "No hardware step detector";
        String monitoring = stepMonitoring
                ? (calibratingStride ? "Stride calibration is active" : "Distance test is active")
                : "Counting is stopped";
        String savedStride = savedCalibratedStrideM > 0
                ? String.format(Locale.US, "%.3f m", savedCalibratedStrideM) : "not calibrated";
        String estimate = savedCalibratedStrideM > 0
                ? String.format(Locale.US, "%.2f m", distanceTestSteps * savedCalibratedStrideM)
                : "unavailable — calibrate stride first";
        String lastStride = Double.isNaN(lastTrialStrideM)
                ? "not recorded" : String.format(Locale.US, "%.3f m", lastTrialStrideM);
        String lastEstimate = Double.isNaN(lastTrialEstimatedDistanceM)
                ? "not available" : String.format(Locale.US, "%.2f m", lastTrialEstimatedDistanceM);
        return getString(R.string.distance_test_summary, sensor, monitoring, distanceTestSteps,
                savedStride, estimate, lastStride, lastEstimate);
    }

    private void finishStrideCalibration(double knownDistanceM) {
        calibratingStride = false;
        pendingStrideCalibrationDistanceM = 0;
        if (distanceTestSteps <= 0) {
            Toast.makeText(this, R.string.stride_calibration_no_steps, Toast.LENGTH_LONG).show();
            refreshFeatureScreen();
            return;
        }
        float strideM = (float) (knownDistanceM / distanceTestSteps);
        if (Float.isNaN(strideM) || Float.isInfinite(strideM) || strideM <= 0) {
            Log.e("IKS_NAV", "Stride calibration produced an invalid stride length");
            Toast.makeText(this, R.string.stride_calibration_save_failed, Toast.LENGTH_LONG).show();
            refreshFeatureScreen();
            return;
        }
        boolean saved = getSharedPreferences(DISTANCE_TEST_PREFERENCES, MODE_PRIVATE).edit()
                .putFloat("calibrated_stride_m", strideM)
                .commit();
        if (saved) {
            savedCalibratedStrideM = strideM;
            Log.i("IKS_NAV", "Saved calibrated stride: " + strideM + " m from " + distanceTestSteps + " steps");
            Toast.makeText(this, getString(R.string.stride_calibration_saved, strideM), Toast.LENGTH_LONG).show();
        } else {
            Log.e("IKS_NAV", "Could not persist calibrated stride");
            Toast.makeText(this, R.string.stride_calibration_save_failed, Toast.LENGTH_LONG).show();
        }
        refreshFeatureScreen();
    }

    void recordHeadingTestFromScreen() {
        recordHeadingTest();
    }

    void recordSetupDetailsFromScreen() {
        recordSetupDetails();
    }

    void recordClockTestFromScreen() {
        recordClockTest();
    }

    void setMetricUnits(boolean metric) {
        isMetric = metric;
        getSharedPreferences("siddhantanav_preferences", MODE_PRIVATE).edit()
                .putBoolean("metric_units", metric).apply();
        refreshFeatureScreen();
        refreshLiveNavigationScreen();
    }

    boolean isMetricUnits() {
        return isMetric;
    }

    String getSiddhantaToolsSummary() {
        SiddhantaCalculator.SiddhantaSnapshot snapshot = siddhantaCalculator.calculateNow();
        double ghati = SiddhantaCalculator.calculateGhati(Calendar.getInstance(),
                SiddhantaCalculator.HYDERABAD_LONGITUDE);
        SuryaSiddhantaSolar.Result sun = getCurrentSolarPosition();
        return String.format(Locale.getDefault(),
                "Nakshatra · %s\nLagna · %s\nAuspicious direction · %s\n"
                        + "Desantara · %.4f yojana\nGhati · %.2f\n"
                        + "Surya Siddhanta solar azimuth · %.1f°\nSolar altitude · %.1f°\n\n"
                        + "These values use the app's existing simplified calculations; "
                        + "they are not presented as precision ephemeris results.",
                snapshot.nakshatra, snapshot.lagna, snapshot.auspiciousDirection,
                snapshot.desantara, ghati, sun.azimuthDeg, sun.altitudeDeg);
    }

    String getCsvStatusSummary() {
        return getCsvFileStatus("heading_test.csv") + "\n"
                + getCsvFileStatus("distance_test.csv") + "\n"
                + getCsvFileStatus("clock_test.csv") + "\n"
                + getCsvFileStatus("setup_test.csv")
                + "\n\nFiles remain in app-specific storage; exporting makes a copy.";
    }

    private String getCsvFileStatus(String fileName) {
        File file = getCsvFile(fileName);
        if (file == null || !file.isFile()) return fileName + " · no records";
        int lines = 0;
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
            while (reader.readLine() != null) lines++;
        } catch (IOException e) {
            Log.e(TAG, "Unable to read CSV status for " + fileName, e);
            return fileName + " · unable to read";
        }
        int rows = Math.max(0, lines - 1);
        return String.format(Locale.getDefault(), "%s · %d record(s) · %s",
                fileName, rows, android.text.format.Formatter.formatShortFileSize(this, file.length()));
    }

    File getCsvFile(String fileName) {
        File directory = getExternalFilesDir(null);
        return directory == null ? null : new File(directory, fileName);
    }

    File[] getCsvFiles() {
        File directory = getExternalFilesDir(null);
        if (directory == null) return null;
        File[] csvFiles = directory.listFiles((dir, name) ->
                name.toLowerCase(Locale.ROOT).endsWith(".csv") && new File(dir, name).isFile());
        if (csvFiles != null) {
            java.util.Arrays.sort(csvFiles, (left, right) ->
                    left.getName().compareToIgnoreCase(right.getName()));
        }
        return csvFiles;
    }

    String getDeviceAndVersionSummary() {
        return Build.MODEL + "\nAndroid " + Build.VERSION.RELEASE
                + "\nOffline map · " + (isOfflineMapAvailable() ? "available" : "not found")
                + "\nGraphHopper · " + (isRoutingEngineReady() ? "ready" : "not ready");
    }

    String getLiveHeadingLabel() {
        return hasHeadingReading
                ? getString(R.string.live_heading_value, currentBearing)
                : getString(R.string.live_heading_unavailable);
    }

    String getRemainingDistanceLabel() {
        if (!isNavigating || routePointList == null || routePointList.size() < 2) {
            return getString(R.string.live_route_not_ready);
        }
        double remainingKm = 0;
        for (int i = pdrRouteIndex; i < routePointList.size() - 1; i++) {
            remainingKm += calculateDistance(routePointList.getLat(i), routePointList.getLon(i),
                    routePointList.getLat(i + 1), routePointList.getLon(i + 1));
        }
        if (isMetric) {
            return remainingKm < 1
                    ? getString(R.string.live_remaining_m, remainingKm * 1000)
                    : getString(R.string.live_remaining_km, remainingKm);
        }
        double remainingMiles = remainingKm * 0.621371;
        return remainingMiles < 0.1
                ? getString(R.string.live_remaining_ft, remainingMiles * 5280)
                : getString(R.string.live_remaining_mi, remainingMiles);
    }

    void toggleNavigationPaused() {
        if (!isNavigating) return;
        isNavigationPaused = !isNavigationPaused;
        refreshLiveNavigationScreen();
    }

    void recenterNavigationMap() {
        if (vtmMap == null || navPointer == null || navPointer.geoPoint == null) return;
        vtmMap.animator().animateTo(navPointer.geoPoint);
    }

    void endNavigation() {
        if (sensorManager != null) sensorManager.unregisterListener(sensorListener);
        isNavigating = false;
        isNavigationPaused = false;
        showFeatureScreen("route_planner");
    }

    private void setupBottomSheet() {
        navigationSheetBehavior = BottomSheetBehavior.from(binding.navigationBottomSheet);
        navigationSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
    }

    private void updatePanchanga() {
        SiddhantaCalculator.SiddhantaSnapshot snapshot = siddhantaCalculator.calculateNow();
        binding.tvHeaderNakshatra.setText("NAKSHATRA: " + snapshot.nakshatra.toUpperCase(Locale.US));
        binding.tvHeaderTithi.setText("LAGNA: " + snapshot.lagna.toUpperCase(Locale.US)
                + " | DIG-BALA: " + snapshot.auspiciousDirection.name());
        binding.tvHoloDesantara.setText(snapshot.formatDesantara());
        binding.tvSheetDesantara.setText(String.format(Locale.US, "%.4f", snapshot.desantara));
    }

    private void updateGhati() {
        double ghatiDecimal = SiddhantaCalculator.calculateGhati(Calendar.getInstance(), SiddhantaCalculator.HYDERABAD_LONGITUDE);
        int ghati = (int) ghatiDecimal;
        int vighati = (int) ((ghatiDecimal - ghati) * 60);
        
        @SuppressLint("DefaultLocale")
        String ghatiStr = String.format("%02d:%02d G", ghati, vighati);
        binding.tvHeaderGhati.setText(ghatiStr);
    }

    private void updateDesantara(double currentLon) {
        double desantara = SuryaSiddhantaCalc.calculateDesantara(currentLon);
        @SuppressLint("DefaultLocale")
        String desStr = String.format("DES: %.4f", desantara);
        binding.tvHoloDesantara.setText(desStr);
        binding.tvSheetDesantara.setText(desStr.replace("DES: ", ""));
    }

    private void checkDishaShoola(float bearing) {
        int dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        String inauspiciousDir = "";
        float targetBearing = -1;

        switch (dayOfWeek) {
            case Calendar.SUNDAY: inauspiciousDir = "NORTH"; targetBearing = 0; break;
            case Calendar.MONDAY: inauspiciousDir = "EAST"; targetBearing = 90; break;
            case Calendar.TUESDAY: inauspiciousDir = "NORTH"; targetBearing = 0; break;
            case Calendar.WEDNESDAY: inauspiciousDir = "NORTH"; targetBearing = 0; break;
            case Calendar.THURSDAY: inauspiciousDir = "SOUTH"; targetBearing = 180; break;
            case Calendar.FRIDAY: inauspiciousDir = "WEST"; targetBearing = 270; break;
            case Calendar.SATURDAY: inauspiciousDir = "EAST"; targetBearing = 90; break;
        }

        if (!inauspiciousDir.isEmpty()) {
            float diff = Math.abs(bearing - targetBearing);
            if (diff > 180) diff = 360 - diff;
            
            if (diff < 30) { 
                binding.tvHeaderNakshatra.setTextColor(Color.RED);
                binding.tvHeaderNakshatra.setText("DISHA SHOOLA: " + inauspiciousDir);
            } else {
                binding.tvHeaderNakshatra.setTextColor(Color.parseColor("#1D3557"));
                updatePanchanga(); 
            }
        }
    }

    private void animateUIEntrance() {
        binding.glassHeader.setTranslationY(-300f);
        binding.glassHeader.animate().translationY(0).setDuration(1000).setStartDelay(500).start();
    }

    // ── Sun-lock calibration: 2-second camera-aim sample window ──
    private void startSunLock() {
        if (calibrating) {
            Toast.makeText(this, "Already calibrating — hold steady on the Sun", Toast.LENGTH_SHORT).show();
            return;
        }
        startCompassMonitoring();
        if (startPoint == null) setStartPoint(CHARMINAR);
        calibrating = true;
        calibrator.begin();
        calibrationSampleCount = 0;
        latestCameraAzimuth = Double.NaN;
        latestCameraElevation = Double.NaN;
        calibrationOutcome = null;
        calibrateEndTime = System.currentTimeMillis() + 2000;
        binding.tvCalibResult.setText("Calibration: aim at Sun (2s)...");
        refreshCompassAndCalibrationScreens();
        Toast.makeText(this, "Lock on Sun — point phone at the Sun for 2 seconds", Toast.LENGTH_LONG).show();

        animationHandler.postDelayed(() -> {
            long now = System.currentTimeMillis();
            double lat = startPoint != null ? startPoint.getLatitude() : CHARMINAR.getLatitude();
            double lon = startPoint != null ? startPoint.getLongitude() : CHARMINAR.getLongitude();
            SolarHeadingCalibrator.Outcome o = calibrator.finish(now, lat, lon);
            calibrating = false;
            calibrationSampleCount = calibrator.getSampleCount();
            double meanCameraElev = calibrator.getMeanCameraElevationDeg();
            if (o != null) {
                calibrationOutcome = o;
                if (o.ok) {
                    calibrationCompletedAtMs = now;
                    setHeadingMode(HeadingMode.SUN_CALIBRATED);
                }
                binding.tvCalibResult.setText("Calibration: " + o.reason + " | offset="
                        + String.format(Locale.US, "%.2f°", o.offsetDeg)
                        + " | sunAz=" + String.format(Locale.US, "%.1f°", o.sunAzimuthDeg)
                        + " | alt=" + String.format(Locale.US, "%.1f°", o.sunAltitudeDeg));
                Toast.makeText(this, o.reason + " offset=" + String.format(Locale.US, "%.2f°", o.offsetDeg), Toast.LENGTH_LONG).show();
                Log.d("IKS_NAV", "sunLock finish ok=" + o.ok + " reason=" + o.reason + " offset=" + o.offsetDeg
                        + " meanCameraElev=" + String.format(Locale.US, "%.2f", meanCameraElev)
                        + " sunAz=" + o.sunAzimuthDeg + " sunAlt=" + o.sunAltitudeDeg + " spread=" + o.sampleSpreadDeg);
            } else {
                binding.tvCalibResult.setText("Calibration: cancelled");
                Toast.makeText(this, "Calibration cancelled", Toast.LENGTH_SHORT).show();
            }
            refreshCompassAndCalibrationScreens();
        }, 2000);
    }

    // ── Heading-test mode: one tap records all heading methods from one sensor sample ──
    private void recordHeadingTest() {
        if (!hasHeadingReading) {
            Toast.makeText(this, R.string.heading_test_wait_for_sensor, Toast.LENGTH_SHORT).show();
            return;
        }

        android.content.SharedPreferences preferences =
                getSharedPreferences(HEADING_TEST_PREFERENCES, MODE_PRIVATE);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, padding / 2, padding, 0);

        EditText trialId = new EditText(this);
        trialId.setHint(R.string.heading_test_trial_id);
        trialId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        long nextTrialId = preferences.getLong("next_trial_id", 1L);
        trialId.setText(Long.toString(nextTrialId));

        EditText routeId = new EditText(this);
        routeId.setHint(R.string.heading_test_route_id);
        routeId.setSingleLine(true);
        routeId.setText(preferences.getString("last_route_id", ""));

        EditText trueBearing = new EditText(this);
        trueBearing.setHint(R.string.heading_test_true_bearing);
        trueBearing.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        trueBearing.setText(preferences.getString("last_true_bearing", ""));

        form.addView(trialId);
        form.addView(routeId);
        form.addView(trueBearing);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.heading_test_dialog_title)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.heading_test_record, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String trialText = trialId.getText().toString().trim();
                    String routeText = routeId.getText().toString().trim();
                    String bearingText = trueBearing.getText().toString().trim();
                    if (trialText.isEmpty()) {
                        trialId.setError(getString(R.string.heading_test_invalid_trial));
                        return;
                    }
                    if (routeText.isEmpty()) {
                        routeId.setError(getString(R.string.heading_test_route_required));
                        return;
                    }
                    if (bearingText.isEmpty()) {
                        trueBearing.setError(getString(R.string.heading_test_bearing_required));
                        return;
                    }

                    long trialNumber;
                    try {
                        trialNumber = Long.parseLong(trialText);
                    } catch (NumberFormatException e) {
                        trialId.setError(getString(R.string.heading_test_invalid_trial));
                        return;
                    }
                    double bearing;
                    try {
                        bearing = Double.parseDouble(bearingText);
                    } catch (NumberFormatException e) {
                        trueBearing.setError(getString(R.string.heading_test_invalid_bearing));
                        return;
                    }
                    if (trialNumber < 1 || trialNumber == Long.MAX_VALUE) {
                        trialId.setError(getString(R.string.heading_test_invalid_trial));
                        return;
                    }
                    if (Double.isNaN(bearing) || Double.isInfinite(bearing)
                            || bearing < 0 || bearing > 360) {
                        trueBearing.setError(getString(R.string.heading_test_invalid_bearing));
                        return;
                    }
                    if (!hasHeadingReading) {
                        Toast.makeText(this, R.string.heading_test_wait_for_sensor, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    long now = System.currentTimeMillis();
                    float rawAzimuth = lastRawAzimuth;
                    double fixedAzimuth = wrapAzimuth(rawAzimuth + 1.85);
                    boolean lockOk = calibrator.isValid(now);
                    String calibratedAzimuth = lockOk
                            ? String.format(Locale.US, "%.3f", calibrator.apply(rawAzimuth)) : "";
                    String offset = lockOk
                            ? String.format(Locale.US, "%.3f", calibrator.getOffsetDeg()) : "";
                    double lat = startPoint != null ? startPoint.getLatitude() : CHARMINAR.getLatitude();
                    double lon = startPoint != null ? startPoint.getLongitude() : CHARMINAR.getLongitude();
                    SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(now, lat, lon);
                    String line = String.format(Locale.US,
                            "%d,%d,%s,%.3f,%.3f,%.3f,%s,%.3f,%.3f,%s,%d,%.6f,%.6f,%s",
                            now, trialNumber, escapeCsv(routeText), bearing, rawAzimuth, fixedAzimuth,
                            calibratedAzimuth, sun.azimuthDeg, sun.altitudeDeg, offset,
                            lockOk ? 1 : 0, lat, lon, headingMode.name());
                    if (appendNamedCsv("heading_test.csv", HEADING_TEST_HEADER + "\n", line)) {
                        boolean preferencesSaved = preferences.edit()
                                .putLong("next_trial_id", trialNumber + 1)
                                .putString("last_route_id", routeText)
                                .putString("last_true_bearing", bearingText)
                                .commit();
                        Log.d("IKS_NAV", "Heading trial recorded: trial_id=" + trialNumber
                                + " lock_ok=" + (lockOk ? 1 : 0));
                        Toast.makeText(this, preferencesSaved
                                ? R.string.heading_test_recorded
                                : R.string.heading_test_preferences_save_failed, Toast.LENGTH_LONG).show();
                        if (!preferencesSaved) {
                            Log.e("IKS_NAV", "Heading row was written, but trial fields could not be saved");
                        }
                        dialog.dismiss();
                    }
                }));
        dialog.show();
    }

    private void recordDistanceTrial() {
        if (stepMonitoring) {
            Toast.makeText(this, R.string.distance_trial_stop_first, Toast.LENGTH_SHORT).show();
            return;
        }
        if (distanceTestSteps <= 0) {
            Toast.makeText(this, R.string.distance_trial_no_steps, Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, padding / 2, padding, 0);

        EditText routeId = new EditText(this);
        routeId.setHint(R.string.distance_trial_route_id);
        routeId.setSingleLine(true);
        EditText trueDistance = new EditText(this);
        trueDistance.setHint(R.string.distance_trial_true_distance);
        trueDistance.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText endError = new EditText(this);
        endError.setHint(R.string.distance_trial_end_error);
        endError.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(routeId);
        form.addView(trueDistance);
        form.addView(endError);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.distance_trial_dialog_title)
                .setMessage(getString(R.string.distance_trial_steps, distanceTestSteps))
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.distance_trial_record, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String route = routeId.getText().toString().trim();
                    String distanceText = trueDistance.getText().toString().trim();
                    String errorText = endError.getText().toString().trim();
                    if (route.isEmpty()) {
                        routeId.setError(getString(R.string.distance_trial_route_required));
                        return;
                    }
                    double measuredDistance;
                    try {
                        measuredDistance = Double.parseDouble(distanceText);
                    } catch (NumberFormatException e) {
                        trueDistance.setError(getString(R.string.distance_trial_invalid_distance));
                        return;
                    }
                    if (Double.isNaN(measuredDistance) || Double.isInfinite(measuredDistance)
                            || measuredDistance <= 0) {
                        trueDistance.setError(getString(R.string.distance_trial_invalid_distance));
                        return;
                    }
                    double error;
                    try {
                        error = Double.parseDouble(errorText);
                    } catch (NumberFormatException e) {
                        endError.setError(getString(R.string.distance_trial_invalid_error));
                        return;
                    }
                    if (Double.isNaN(error) || Double.isInfinite(error) || error < 0) {
                        endError.setError(getString(R.string.distance_trial_invalid_error));
                        return;
                    }

                    int steps = distanceTestSteps;
                    double strideM = measuredDistance / steps;
                    String estimatedDistance = savedCalibratedStrideM > 0
                            ? String.format(Locale.US, "%.3f", steps * savedCalibratedStrideM) : "";
                    android.content.SharedPreferences preferences =
                            getSharedPreferences(DISTANCE_TEST_PREFERENCES, MODE_PRIVATE);
                    long trialId = preferences.getLong("next_trial_id", 1L);
                    if (trialId < 1 || trialId == Long.MAX_VALUE) {
                        Log.e("IKS_NAV", "Invalid next distance-test trial ID: " + trialId);
                        Toast.makeText(this, R.string.distance_trial_id_error, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String line = String.format(Locale.US,
                            "%d,%d,%s,%d,%.3f,%.3f,%.3f,%s",
                            System.currentTimeMillis(), trialId, escapeCsv(route), steps,
                            measuredDistance, error, strideM, estimatedDistance);
                    if (appendNamedCsv("distance_test.csv",
                            "timestamp,trial_id,route_id,steps,true_distance_m,end_error_m,stride_m,est_distance_m\n",
                            line)) {
                        lastTrialStrideM = strideM;
                        lastTrialEstimatedDistanceM = savedCalibratedStrideM > 0
                                ? steps * savedCalibratedStrideM : Double.NaN;
                        boolean saved = preferences.edit().putLong("next_trial_id", trialId + 1).commit();
                        Log.d("IKS_NAV", "Distance trial recorded: trial_id=" + trialId
                                + " steps=" + steps + " stride_m=" + strideM);
                        refreshFeatureScreen();
                        Toast.makeText(this, saved
                                ? R.string.distance_trial_recorded
                                : R.string.distance_trial_id_save_failed, Toast.LENGTH_LONG).show();
                        if (!saved) {
                            Log.e("IKS_NAV", "Distance row was written, but next trial ID could not be saved");
                        }
                        dialog.dismiss();
                    }
                }));
        dialog.show();
    }

    private void recordSetupDetails() {
        if (setupDialogShowing) return;
        if (hasSetupTestRecord()) {
            Toast.makeText(this, R.string.setup_test_already_recorded, Toast.LENGTH_SHORT).show();
            return;
        }

        setupDialogShowing = true;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, padding / 2, padding, 0);
        EditText placement = new EditText(this);
        placement.setHint(R.string.setup_test_placement);
        placement.setSingleLine(true);
        EditText site = new EditText(this);
        site.setHint(R.string.setup_test_site);
        site.setSingleLine(true);
        EditText notes = new EditText(this);
        notes.setHint(R.string.setup_test_notes);
        notes.setMinLines(2);
        notes.setGravity(android.view.Gravity.TOP);
        form.addView(placement);
        form.addView(site);
        form.addView(notes);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.setup_test_dialog_title)
                .setMessage(R.string.setup_test_dialog_message)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.setup_test_save, null)
                .create();
        dialog.setOnDismissListener(ignored -> setupDialogShowing = false);
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String placementValue = placement.getText().toString().trim();
                    String siteValue = site.getText().toString().trim();
                    String notesValue = notes.getText().toString().trim();
                    if (placementValue.isEmpty()) {
                        placement.setError(getString(R.string.setup_test_placement_required));
                        return;
                    }
                    if (siteValue.isEmpty()) {
                        site.setError(getString(R.string.setup_test_site_required));
                        return;
                    }

                    String appVersion;
                    try {
                        appVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    } catch (PackageManager.NameNotFoundException e) {
                        Log.e("IKS_NAV", "Could not read app version for setup log", e);
                        Toast.makeText(this, R.string.setup_test_version_unavailable, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (appVersion == null || appVersion.trim().isEmpty()) {
                        Log.e("IKS_NAV", "Package has no app version name");
                        Toast.makeText(this, R.string.setup_test_version_unavailable, Toast.LENGTH_LONG).show();
                        return;
                    }

                    String line = String.format(Locale.US, "%d,%s,%s,%s,%s,%s,%s",
                            System.currentTimeMillis(), escapeCsv(Build.MODEL),
                            escapeCsv(Build.VERSION.RELEASE), escapeCsv(appVersion),
                            escapeCsv(placementValue), escapeCsv(siteValue), escapeCsv(notesValue));
                    if (appendNamedCsv("setup_test.csv", SETUP_TEST_HEADER + "\n", line)) {
                        Log.i("IKS_NAV", "First-launch setup record written");
                        Toast.makeText(this, R.string.setup_test_recorded, Toast.LENGTH_LONG).show();
                        refreshFeatureScreen();
                        dialog.dismiss();
                    }
                }));
        dialog.show();
    }

    private boolean hasSetupTestRecord() {
        File file = getCsvFile("setup_test.csv");
        if (file == null || !file.isFile() || file.length() == 0) return false;
        try (java.io.BufferedReader reader =
                     new java.io.BufferedReader(new java.io.FileReader(file))) {
            String header = reader.readLine();
            String record = reader.readLine();
            return SETUP_TEST_HEADER.equals(header) && record != null;
        } catch (IOException e) {
            Log.e("IKS_NAV", "Could not check whether setup was already recorded", e);
        }
        return false;
    }

    private void promptSetupDetailsIfNeeded() {
        if (setupPromptAttempted) return;
        setupPromptAttempted = true;
        if (!hasSetupTestRecord()) recordSetupDetails();
    }

    private void recordClockTest() {
        EditText clockError = new EditText(this);
        clockError.setHint(R.string.clock_test_error_hint);
        clockError.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.clock_test_dialog_title)
                .setView(clockError)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.clock_test_record, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int errorMinutes;
                    try {
                        errorMinutes = Integer.parseInt(clockError.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        clockError.setError(getString(R.string.clock_test_error_invalid));
                        return;
                    }
                    if (errorMinutes != 0 && errorMinutes != 3) {
                        clockError.setError(getString(R.string.clock_test_error_invalid));
                        return;
                    }

                    long now = System.currentTimeMillis();
                    boolean lockOk = calibrator.isValid(now);
                    String offset = lockOk
                            ? String.format(Locale.US, "%.3f", calibrator.getOffsetDeg()) : "";
                    double[] coordinates = getCalibrationCoordinates();
                    SuryaSiddhantaSolar.Result sun =
                            SuryaSiddhantaSolar.compute(now, coordinates[0], coordinates[1]);
                    String line = String.format(Locale.US, "%d,%d,%s,%.3f,%.3f",
                            now, errorMinutes, offset, sun.azimuthDeg, sun.altitudeDeg);
                    if (appendNamedCsv("clock_test.csv", CLOCK_TEST_HEADER + "\n", line)) {
                        Log.d("IKS_NAV", "Clock test recorded: clock_error_min=" + errorMinutes
                                + " lock_ok=" + (lockOk ? 1 : 0));
                        Toast.makeText(this, R.string.clock_test_recorded, Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                }));
        dialog.show();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private boolean migrateLegacyHeadingCsv() {
        File current = getCsvFile("heading_test.csv");
        if (current == null) {
            Log.e("IKS_NAV", "Cannot access app-specific files directory for heading CSV migration");
            return false;
        }
        if (!current.isFile()) return true;

        try (java.io.BufferedReader reader =
                     new java.io.BufferedReader(new java.io.FileReader(current))) {
            String header = reader.readLine();
            if (header != null && header.startsWith(
                    "timestamp,trial_id,route_id,true_bearing,raw_az,fixed185_az,calibrated_az")) {
                return true;
            }
            if (!LEGACY_HEADING_TEST_HEADER.equals(header)) {
                Log.e("IKS_NAV", "Unrecognized heading_test.csv header; leaving file unchanged");
                Toast.makeText(this, R.string.heading_test_migration_failed, Toast.LENGTH_LONG).show();
                return false;
            }
        } catch (IOException e) {
            Log.e("IKS_NAV", "Could not inspect legacy heading CSV", e);
            return false;
        }

        File legacy = getCsvFile("heading_test_old.csv");
        if (legacy == null || legacy.exists()) {
            Log.e("IKS_NAV", "Cannot migrate heading_test.csv because heading_test_old.csv already exists");
            Toast.makeText(this, R.string.heading_test_migration_failed, Toast.LENGTH_LONG).show();
            return false;
        }
        if (!current.renameTo(legacy)) {
            Log.e("IKS_NAV", "Could not rename heading_test.csv to heading_test_old.csv");
            Toast.makeText(this, R.string.heading_test_migration_failed, Toast.LENGTH_LONG).show();
            return false;
        }
        Log.i("IKS_NAV", "Moved legacy heading_test.csv to heading_test_old.csv");
        return true;
    }

    private double wrapAzimuth(double azimuth) {
        return ((azimuth % 360.0) + 360.0) % 360.0;
    }

    private boolean appendNamedCsv(String fileName, String header, String line) {
        File dir = getExternalFilesDir(null);
        if (dir == null) {
            Log.e("IKS_NAV", "CSV write failed: app-specific files directory unavailable for " + fileName);
            Toast.makeText(this, R.string.csv_write_failed, Toast.LENGTH_LONG).show();
            return false;
        }
        File csv = new File(dir, fileName);
        if (csv.isFile() && csv.length() > 0) {
            try (java.io.BufferedReader reader =
                         new java.io.BufferedReader(new java.io.FileReader(csv))) {
                String existingHeader = reader.readLine();
                String expectedHeader = header.endsWith("\n")
                        ? header.substring(0, header.length() - 1) : header;
                boolean matches = expectedHeader.equals(existingHeader);
                if (!matches) {
                    Log.e("IKS_NAV", "Refusing to append to " + fileName + " with an unexpected header");
                    Toast.makeText(this, R.string.csv_schema_mismatch, Toast.LENGTH_LONG).show();
                    return false;
                }
            } catch (IOException e) {
                Log.e("IKS_NAV", "Could not validate " + fileName + " before append", e);
                Toast.makeText(this, R.string.csv_write_failed, Toast.LENGTH_LONG).show();
                return false;
            }
        }
        boolean headerNeeded = !csv.exists() || csv.length() == 0;
        try (FileWriter w = new FileWriter(csv, true)) {
            if (headerNeeded) {
                w.write(header);
            }
            w.write(line + "\n");
            refreshFeatureScreen();
            return true;
        } catch (IOException e) {
            Log.e("IKS_NAV", "CSV write failed for " + fileName, e);
            Toast.makeText(this, R.string.csv_write_failed, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview);
            } catch (Exception e) {
                Log.e(TAG, "Camera init failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @SuppressLint("MissingPermission")
    private org.mapsforge.core.model.LatLong getCellTowerCoords() {
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (tm == null || !hasLocationPermission() || !hasPhoneStatePermission()) {
            return null;
        }
        List<CellInfo> cellInfoList;
        try {
            cellInfoList = tm.getAllCellInfo();
        } catch (SecurityException e) {
            Log.w(TAG, "Cell info permission unavailable; skipping tower lookup.", e);
            return null;
        }
        if (cellInfoList == null || cellInfoList.isEmpty()) return null;

        TowerRepository repository = TowerRepository.getInstance();
        for (CellInfo info : cellInfoList) {
            if (info.isRegistered()) {
                int mcc = 0, mnc = 0, lac = 0, cid = 0;
                if (info instanceof CellInfoLte) {
                    CellInfoLte lte = (CellInfoLte) info;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        mcc = lte.getCellIdentity().getMccString() != null ? Integer.parseInt(lte.getCellIdentity().getMccString()) : 0;
                        mnc = lte.getCellIdentity().getMncString() != null ? Integer.parseInt(lte.getCellIdentity().getMncString()) : 0;
                    } else {
                        mcc = lte.getCellIdentity().getMcc();
                        mnc = lte.getCellIdentity().getMnc();
                    }
                    lac = lte.getCellIdentity().getTac();
                    cid = lte.getCellIdentity().getCi();
                } else if (info instanceof CellInfoGsm) {
                    CellInfoGsm gsm = (CellInfoGsm) info;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        mcc = gsm.getCellIdentity().getMccString() != null ? Integer.parseInt(gsm.getCellIdentity().getMccString()) : 0;
                        mnc = gsm.getCellIdentity().getMncString() != null ? Integer.parseInt(gsm.getCellIdentity().getMncString()) : 0;
                    } else {
                        mcc = gsm.getCellIdentity().getMcc();
                        mnc = gsm.getCellIdentity().getMnc();
                    }
                    lac = gsm.getCellIdentity().getLac();
                    cid = gsm.getCellIdentity().getCid();
                } else if (info instanceof CellInfoWcdma) {
                    CellInfoWcdma wcdma = (CellInfoWcdma) info;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        mcc = wcdma.getCellIdentity().getMccString() != null ? Integer.parseInt(wcdma.getCellIdentity().getMccString()) : 0;
                        mnc = wcdma.getCellIdentity().getMncString() != null ? Integer.parseInt(wcdma.getCellIdentity().getMncString()) : 0;
                    } else {
                        mcc = wcdma.getCellIdentity().getMcc();
                        mnc = wcdma.getCellIdentity().getMnc();
                    }
                    lac = wcdma.getCellIdentity().getLac();
                    cid = wcdma.getCellIdentity().getCid();
                }

                org.mapsforge.core.model.LatLong towerLoc = repository.getTowerLocation(mcc, mnc, lac, cid);
                if (towerLoc != null) return towerLoc;
            }
        }
        return null;
    }

    private void calibrateVedicLandmark() {
        if (!hasLocationPermission() || !hasPhoneStatePermission()) {
            runOnUiThread(() -> {
                setStartPoint(CHARMINAR);
                if (vtmMap != null) {
                    vtmMap.setMapPosition(CHARMINAR.getLatitude(), CHARMINAR.getLongitude(), 1 << 15);
                    vtmMap.updateMap(true);
                }
                binding.mapView.animate().alpha(1.0f).setDuration(500).start();
            });
            return;
        }

        TowerRepository repository = TowerRepository.getInstance();
        repository.loadTowersAsync(this, () -> {
            org.mapsforge.core.model.LatLong towerLoc = getCellTowerCoords();
            if (towerLoc != null) {
                String nearestId = repository.getNearestTower(towerLoc.latitude, towerLoc.longitude);
                if (nearestId.contains(" (")) {
                    nearestId = nearestId.substring(0, nearestId.indexOf(" ("));
                }
                final String finalLandmark = nearestId;
                runOnUiThread(() -> {
                    GeoPoint start = new GeoPoint(towerLoc.latitude, towerLoc.longitude);
                    currentLat = towerLoc.latitude;
                    currentLon = towerLoc.longitude;
                    
                    // VTM Equivalent of MapLibre SymbolManager marker dropping
                    setStartPoint(start);
                    
                    if (vtmMap != null) {
                        vtmMap.setMapPosition(towerLoc.latitude, towerLoc.longitude, 1 << 16);
                        
                        ValueAnimator pulse = ValueAnimator.ofFloat(1f, 1.2f, 1f);
                        pulse.setDuration(400);
                        pulse.addUpdateListener(anim -> vtmMap.updateMap(true));
                        pulse.start();
                    }
                    
                    binding.mapView.animate().alpha(1.0f).setDuration(500).start();
                    binding.tvHeaderNakshatra.setText("Vedic Landmark Locked: " + finalLandmark);
                    binding.tvHeaderNakshatra.setTextColor(Color.parseColor("#FF9933"));
                    Toast.makeText(this, "Calibrated via Vedic Tower Fix", Toast.LENGTH_SHORT).show();
                });
            } else {
                runOnUiThread(() -> {
                    setStartPoint(CHARMINAR);
                    if (vtmMap != null) {
                        vtmMap.setMapPosition(CHARMINAR.getLatitude(), CHARMINAR.getLongitude(), 1 << 15);
                        vtmMap.updateMap(true);
                    }
                    binding.mapView.animate().alpha(1.0f).setDuration(500).start();
                });
            }
        });
    }

    @SuppressLint("MissingPermission")
    void onMyLocationClick() {
        if (!hasLocationPermission()) {
            locationPermissionRequest.launch(new String[]{
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.READ_PHONE_STATE
            });
            return;
        }

        org.mapsforge.core.model.LatLong towerLoc = getCellTowerCoords();
        GeoPoint locationFound = null;
        String towerName = "Unknown GPS";

        if (towerLoc != null) {
            locationFound = new GeoPoint(towerLoc.latitude, towerLoc.longitude);
            TowerRepository repository = TowerRepository.getInstance();
            String nearestId = repository.getNearestTower(towerLoc.latitude, towerLoc.longitude);
            if (nearestId.contains(" (")) {
                nearestId = nearestId.substring(0, nearestId.indexOf(" ("));
            }
            towerName = nearestId;
        } else {
            android.location.LocationManager lm = (android.location.LocationManager) getSystemService(Context.LOCATION_SERVICE);
            android.location.Location lastLoc = null;
            if (lm != null) {
                try {
                    lastLoc = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                    if (lastLoc == null) lastLoc = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                } catch (SecurityException e) {
                    Log.w(TAG, "Location permission unavailable; using fallback.", e);
                }
            }
            if (lastLoc != null) {
                locationFound = new GeoPoint(lastLoc.getLatitude(), lastLoc.getLongitude());
            } else {
                locationFound = CHARMINAR;
            }
        }

        final GeoPoint finalLocation = locationFound;
        final String finalTowerName = towerName;
        runOnUiThread(() -> {
            setStartPoint(finalLocation);
            
            if (vtmMap != null) {
                vtmMap.setMapPosition(finalLocation.getLatitude(), finalLocation.getLongitude(), 1 << 16);
                vtmMap.updateMap(true);
            }
            
            binding.tvHeaderNakshatra.setText("Vedic Landmark: " + finalTowerName + " Detected.");
            binding.tvHeaderNakshatra.setTextColor(Color.parseColor("#FF9933"));
        });
    }

    boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPhoneStatePermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    private void updateTelemetry(double distKm, long mins) {
        String distStr = isMetric
                ? String.format(Locale.US, "%.1f km", distKm)
                : String.format(Locale.US, "%.1f mi", distKm * 0.621371);
        binding.tvSheetDistance.setText(distStr);
        binding.tvSheetEta.setText(mins + " min");
        if (endPoint != null) {
            double desantara = SuryaSiddhantaCalc.calculateDesantara(endPoint.getLongitude());
            binding.tvSheetDesantara.setText(String.format(Locale.US, "%.4f", desantara));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding.mapView != null) binding.mapView.onResume();
        if (!setupPromptAttempted) {
            binding.getRoot().post(this::promptSetupDetailsIfNeeded);
        }
    }
    @Override protected void onPause() { super.onPause(); if (binding.mapView != null) binding.mapView.onPause(); }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (binding.mapView != null) binding.mapView.onDestroy();
        if (routingManager != null) routingManager.close();
    }
}
