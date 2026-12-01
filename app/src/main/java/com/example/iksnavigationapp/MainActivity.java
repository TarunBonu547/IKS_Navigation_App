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
import android.widget.TextView;
import android.widget.Toast;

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
    private boolean isSiddhantaMode = false;
    private boolean isARMode = false;
    private boolean isMetric = false;
    private int stepCount = 0;

    // ── Sun-aligned heading calibration ──
    private final SolarHeadingCalibrator calibrator = new SolarHeadingCalibrator();
    private boolean useFixedOffset = false;      // toggle: fixed 1.85 deg vs calibrated
    private boolean calibrating = false;
    private long calibrateEndTime = 0;
    private TextView tvCalibLabel;               // shows reason + offset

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidGraphicFactory.createInstance(getApplication());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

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
            }
        );

        binding.mapView.setAlpha(0.8f);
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

    class TouchLayer extends org.oscim.layers.Layer implements org.oscim.event.GestureListener {

        public TouchLayer(Map map) { super(map); }

        @Override
        public boolean onGesture(org.oscim.event.Gesture g, org.oscim.event.MotionEvent e) {
            if (g == org.oscim.event.Gesture.TAP) {
                GeoPoint p = vtmMap.viewport().fromScreenPoint(e.getX(), e.getY());
                if (mapSelectionMode == MapSelectionMode.SETTING_START) {
                    runOnUiThread(() -> {
                        confirmStartPoint(p);
                        getNearestLandmark(p);
                    });
                    return true;
                } else if (mapSelectionMode == MapSelectionMode.SETTING_END) {
                    runOnUiThread(() -> confirmEndPoint(p));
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
                () -> {
                    isInitialized = true;
                    runOnUiThread(() -> {
                        binding.locatingOverlay.setVisibility(View.GONE);
                        Toast.makeText(this, "Navigation Ready", Toast.LENGTH_SHORT).show();
                    });
                },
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
    }
    private void focusRouteCard(View activeCard) {
        binding.cardRouteSaffron.setAlpha(activeCard == binding.cardRouteSaffron ? 1f : 0.4f);
        binding.cardRouteBlue.setAlpha(activeCard == binding.cardRouteBlue ? 1f : 0.4f);
        binding.cardRouteGrey.setAlpha(activeCard == binding.cardRouteGrey ? 1f : 0.4f);

        if (activeCard == binding.cardRouteSaffron) routePointList = saffronPoints;
        else if (activeCard == binding.cardRouteBlue) routePointList = bluePoints;
        else if (activeCard == binding.cardRouteGrey) routePointList = greyPoints;

        renderStaticRoutes(activeCard);
        if (routePointList != null && routePointList.size() > 1) {
            binding.btnStartNavigationTrigger.setVisibility(View.VISIBLE);
        }
    }

    private void calcThreePaths() {
        if (routingManager == null || !routingManager.isReady() || startPoint == null || endPoint == null) return;

        new Thread(() -> {
            GHResponse resMain = routingManager.calculateAuspiciousRoute(
                    startPoint.getLatitude(), startPoint.getLongitude(),
                    endPoint.getLatitude(), endPoint.getLongitude());

            GHResponse resAlt = routingManager.calculateAlternatives(
                    startPoint.getLatitude(), startPoint.getLongitude(),
                    endPoint.getLatitude(), endPoint.getLongitude());

            runOnUiThread(() -> {
                if (resMain != null && !resMain.hasErrors()) {
                    saffronPoints = resMain.getBest().getPoints();
                    double dist = resMain.getBest().getDistance() / 1000.0;
                    long time = resMain.getBest().getTime() / 60000;
                    ResponsePath shortestPath = resMain.getBest();
                    ResponsePath siddhantaPath = chooseSiddhantaPath(resMain, resAlt);
                    saffronPoints = siddhantaPath.getPoints();
                    bluePoints = shortestPath.getPoints();
                    dist = siddhantaPath.getDistance() / 1000.0;
                    time = siddhantaPath.getTime() / 60000;
                    binding.tvSaffronEta.setText(time + " min • " + String.format(Locale.US, "%.1f", dist) + " km");
                }
                
                if (resAlt != null && !resAlt.hasErrors() && resAlt.getAll().size() >= 1) {
                    ResponsePath path2 = resAlt.getAll().size() > 1 ? resAlt.getAll().get(1) : resAlt.getBest();
                    ResponsePath path3 = resAlt.getAll().size() > 2 ? resAlt.getAll().get(2) : path2;
                    
                    bluePoints = path2.getPoints();
                    double distB = path2.getDistance() / 1000.0;
                    long timeB = path2.getTime() / 60000;
                    binding.tvBlueEta.setText(timeB + " min • " + String.format(Locale.US, "%.1f", distB) + " km");
                    
                    greyPoints = path3.getPoints();
                    double distG = path3.getDistance() / 1000.0;
                    long timeG = path3.getTime() / 60000;
                    binding.tvGreyEta.setText(timeG + " min • " + String.format(Locale.US, "%.1f", distG) + " km");
                } else {
                    bluePoints = saffronPoints;
                    greyPoints = saffronPoints;
                    binding.tvBlueEta.setText(binding.tvSaffronEta.getText());
                    binding.tvGreyEta.setText(binding.tvSaffronEta.getText());
                }

                binding.routeCardsContainer.setVisibility(View.VISIBLE);
                binding.btnStartNavigationTrigger.setVisibility(View.GONE);
                animateNavigationEntrance();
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
        // Smoothly expand bottom sheet
        navigationSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);

        // Transition UI (Sidebar removed, so no sidebar animation needed)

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
        binding.cbFixedOffset.setOnCheckedChangeListener((button, checked) -> {
            useFixedOffset = checked;
            binding.tvCalibResult.setText("Offset mode: " + (checked ? "fixed 1.85°" : "calibrated"));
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

    private void startNavigation() {
        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "Set start and end points first", Toast.LENGTH_SHORT).show();
            return;
        }
        isNavigating = true;
        pdrRouteIndex = 0;
        navigationSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        // navActiveCard removed
        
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
                if (calibrating && System.currentTimeMillis() < calibrateEndTime) {
                    calibrator.addSample(rawAzimuth);
                }
                if (useFixedOffset) {
                    currentBearing = rawAzimuth + 1.85f;
                    if (currentBearing < 0) currentBearing += 360;
                } else {
                    currentBearing = (float) calibrator.apply(rawAzimuth);
                }
                
                if (isNavigating && navPointer != null) {
                    navPointer.setRotation(currentBearing);
                    vtmMap.updateMap(true);
                }

                if (isARMode) {
                    binding.arOverlayView.updateRotation(currentBearing, (float)Math.toDegrees(orientation[1]), (float)Math.toDegrees(orientation[2]));
                    binding.arOverlayView.updatePosition(currentLat, currentLon);
                }
            } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
                handleStep();
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private void handleStep() {
        if (!isNavigating || routePointList == null || pdrRouteIndex >= routePointList.size() - 1) return;
        stepCount++;
        pdrRouteIndex++;
        
        GeoPoint nextPos = new GeoPoint(routePointList.getLat(pdrRouteIndex), routePointList.getLon(pdrRouteIndex));
        runOnUiThread(() -> {
            if (navPointer != null && markersLayer != null) {
                navPointer.geoPoint = nextPos;
                vtmMap.updateMap(true);
            }
            vtmMap.animator().animateTo(nextPos);
            binding.tvHoloSteps.setText("STEPS: " + stepCount);
        });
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

    // ── Sun-lock calibration: 2-second raw-azimuth sample window ──
    private void startSunLock() {
        if (calibrating) {
            Toast.makeText(this, "Already calibrating — hold steady on the Sun", Toast.LENGTH_SHORT).show();
            return;
        }
        if (startPoint == null) setStartPoint(CHARMINAR);
        calibrating = true;
        calibrator.begin();
        calibrateEndTime = System.currentTimeMillis() + 2000;
        binding.tvCalibResult.setText("Calibration: aim at Sun (2s)...");
        Toast.makeText(this, "Lock on Sun — point phone at the Sun for 2 seconds", Toast.LENGTH_LONG).show();

        animationHandler.postDelayed(() -> {
            long now = System.currentTimeMillis();
            double lat = startPoint != null ? startPoint.getLatitude() : CHARMINAR.getLatitude();
            double lon = startPoint != null ? startPoint.getLongitude() : CHARMINAR.getLongitude();
            SolarHeadingCalibrator.Outcome o = calibrator.finish(now, lat, lon);
            calibrating = false;
            if (o != null) {
                binding.tvCalibResult.setText("Calibration: " + o.reason + " | offset="
                        + String.format(Locale.US, "%.2f°", o.offsetDeg)
                        + " | sunAz=" + String.format(Locale.US, "%.1f°", o.sunAzimuthDeg)
                        + " | alt=" + String.format(Locale.US, "%.1f°", o.sunAltitudeDeg));
                Toast.makeText(this, o.reason + " offset=" + String.format(Locale.US, "%.2f°", o.offsetDeg), Toast.LENGTH_LONG).show();
                Log.d(TAG, "SunLock ok=" + o.ok + " reason=" + o.reason + " offset=" + o.offsetDeg
                        + " sunAz=" + o.sunAzimuthDeg + " alt=" + o.sunAltitudeDeg + " spread=" + o.sampleSpreadDeg);
            } else {
                binding.tvCalibResult.setText("Calibration: cancelled");
                Toast.makeText(this, "Calibration cancelled", Toast.LENGTH_SHORT).show();
            }
        }, 2000);
    }

    // ── Heading-test mode: append one CSV line to external files dir ──
    private void recordHeadingTest() {
        long now = System.currentTimeMillis();
        double lat = startPoint != null ? startPoint.getLatitude() : CHARMINAR.getLatitude();
        double lon = startPoint != null ? startPoint.getLongitude() : CHARMINAR.getLongitude();

        SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(now, lat, lon);
        String method;
        double offsetDeg;
        if (useFixedOffset) {
            method = "fixed185";
            offsetDeg = 1.85;
        } else if (calibrator.isValid(now)) {
            method = "calibrated";
            offsetDeg = calibrator.getOffsetDeg();
        } else {
            method = "raw";
            offsetDeg = 0.0;
        }
        double correctedAz = (lastRawAzimuth + offsetDeg + 360) % 360;

        String line = String.format(Locale.US, "%d,%s,%.3f,%.3f,%.3f,%.3f,%.3f,%.6f,%.6f",
                now, method, lastRawAzimuth, correctedAz, sun.azimuthDeg, sun.altitudeDeg,
                offsetDeg, lat, lon);

        appendCsv(line);
        Log.d("HEADING_TEST", line);
        Toast.makeText(this, "Recorded: " + method + " az=" + String.format(Locale.US, "%.1f", correctedAz), Toast.LENGTH_SHORT).show();
    }

    private void appendCsv(String line) {
        File dir = getExternalFilesDir(null);
        if (dir == null) return;
        File csv = new File(dir, "heading_test.csv");
        boolean headerNeeded = !csv.exists() || csv.length() == 0;
        try (FileWriter w = new FileWriter(csv, true)) {
            if (headerNeeded) {
                w.write("timestamp,method,raw_az,corrected_az,sun_az,sun_alt,offset,lat,lon\n");
            }
            w.write(line + "\n");
        } catch (IOException e) {
            Log.e(TAG, "CSV write failed", e);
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
    private void onMyLocationClick() {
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

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPhoneStatePermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    private void updateTelemetry(double distKm, long mins) {
        String distStr = String.format(Locale.US, "%.1f km", distKm);
        binding.tvSheetDistance.setText(distStr);
        binding.tvSheetEta.setText(mins + " min");
        if (endPoint != null) {
            double desantara = SuryaSiddhantaCalc.calculateDesantara(endPoint.getLongitude());
            binding.tvSheetDesantara.setText(String.format(Locale.US, "%.4f", desantara));
        }
    }

    @Override protected void onResume() { super.onResume(); if (binding.mapView != null) binding.mapView.onResume(); }
    @Override protected void onPause() { super.onPause(); if (binding.mapView != null) binding.mapView.onPause(); }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (binding.mapView != null) binding.mapView.onDestroy();
        if (routingManager != null) routingManager.close();
    }
}
