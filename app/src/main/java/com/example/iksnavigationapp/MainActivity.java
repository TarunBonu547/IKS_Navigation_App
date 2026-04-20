package com.example.iksnavigationapp;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.media.MediaPlayer;
import android.view.ViewGroup.MarginLayoutParams;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import android.content.res.ColorStateList;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.iksnavigationapp.databinding.ActivityMainBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.tabs.TabLayout;
import com.google.common.util.concurrent.ListenableFuture;
import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.config.Profile;
import com.graphhopper.util.Parameters;
import com.graphhopper.util.PointList;
import org.mapsforge.core.graphics.Cap;
import org.mapsforge.core.graphics.Join;
import org.mapsforge.core.graphics.Paint;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.core.util.LatLongUtils;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.util.AndroidUtil;
import org.mapsforge.map.layer.cache.TileCache;
import org.mapsforge.map.layer.overlay.Marker;
import org.mapsforge.map.layer.overlay.Polyline;
import org.mapsforge.map.layer.renderer.TileRendererLayer;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.rendertheme.InternalRenderTheme;
import java.io.File;
/**
 * Siddhāntanav - Premium IKS Navigation
 * Multi-Route Logic, Cell-ID Lookup Expansion, and 2s 'Growing' Animation.
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private static final String TAG = "Siddhantanav";
    private static final LatLong CHARMINAR = new LatLong(17.3616, 78.4747);
    private static final LatLong HYD_CENTER = new LatLong(17.3850, 78.4867);
    private static final int GOOGLE_BLUE = Color.parseColor("#1A73E8");
    private static final int NAVY_BLUE_ALT = Color.parseColor("#2C3E50");
    private static final int SACRED_GLOW = Color.parseColor("#FFD700");
    private static final int SAFFRON_GOLD = Color.parseColor("#FFD700");
    private static final int BRONZE_ACCENT = Color.parseColor("#CD7F32");
    private MediaPlayer mediaPlayer;
    private static final int PERMISSION_REQUEST_CODE = 1001;
    private boolean isInitialized = false;
    private boolean isLocationFixed = false;
    private boolean isStartLocked = false;
    private boolean isAnimating = false;
    private boolean isARMode = false;
    private GraphHopper hopper;
    private LatLong startPoint, endPoint;
    private DraggableMarker startMarker, endMarker;
    private Marker navPointer;
    private DraggableMarker draggingMarker = null;
    private Marker targetMarker = null;
    private double remainingDistanceMeters = 0;
    private final List<Polyline> routePolylines = new ArrayList<>();
    private Polyline glowPolyline;
    private final List<Marker> landmarkMarkers = new ArrayList<>();
    private final List<IKSMarkerData> iksLandmarkData = new ArrayList<>();
    private List<ResponsePath> currentPaths = new ArrayList<>();
    private ResponsePath selectedPath;
    private static class IKSMarkerData { String name; LatLong position; IKSMarkerData(String name, LatLong position) { this.name = name; this.position = position; } }

    private void animateUIEntrance() { binding.commandSidebar.setTranslationX(200f); binding.commandSidebar.setAlpha(0f); binding.commandSidebar.animate().translationX(0f).alpha(1f).setDuration(800).setInterpolator(new android.view.animation.OvershootInterpolator()).setStartDelay(500).start(); binding.glassHeader.setTranslationY(-200f); binding.glassHeader.animate().translationY(0f).setDuration(600).setInterpolator(new android.view.animation.DecelerateInterpolator()).start(); }
    private BottomSheetBehavior<View> bottomSheetBehavior;
    private final Map<String, LatLong> cellTowerMap = new HashMap<>();
    private final Map<String, List<Landmark>> landmarkRegistry = new HashMap<>();
    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private Sensor stepDetectorSensor;
    private float currentBearing = 0f;
    private boolean isNavigating = false;
    private boolean sensorListenerOn = false;
    private boolean isSiddhantaMode = false;
    private int stepCount = 0;
    private static final double UJJAIN_LONG = 75.7685;
    private static final double YOJANA_KM = 8.0;
    private RouteStreamAdapter routeStreamAdapter;
    private CellPositioningModule cellModule;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidGraphicFactory.createInstance(getApplication());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // Notch Handling
        ViewCompat.setOnApplyWindowInsetsListener(binding.glassHeader, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            MarginLayoutParams mlp = (MarginLayoutParams) v.getLayoutParams();
            mlp.topMargin = systemBars.top + (int)(16 * getResources().getDisplayMetrics().density);
            v.setLayoutParams(mlp);
            return insets;
        });
        loadLandmarksFromCSV();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        binding.mapView.setAlpha(1.0f);
        androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams params = 
            (androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams) binding.mapView.getLayoutParams();
        params.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        params.setMargins(0, 0, 0, 0);
        binding.mapView.setLayoutParams(params);
        initializeCellTowerData();
        setupBottomSheet();
        setupZoomControls();
        setupInteraction();
        setupLayerControls();
        setupDropbox();
        setupRouteStreamList();
        updatePanchanga();
        animateUIEntrance();
        setupPermissionListeners();
        setupSiddhantaToggle();
        setupARToggle();
        
        // Start Animation Loop
        animationHandler.post(animationRunnable);
    }
    private final android.os.Handler animationHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable animationRunnable = new Runnable() {
        @Override
        public void run() {
            if (isNavigating) {
                if (navPointer != null) updateBigBlueChevron(currentBearing);
                if (targetMarker != null) updateModernDestIcon();
            }
            
            // Flow effect for IKS paths (Neon Saffron Polyline)
            if (isSiddhantaMode && !routePolylines.isEmpty()) {
                for (Polyline pl : routePolylines) {
                    if (pl.getPaintStroke().getStrokeWidth() > 20) { // IKS is 28f
                        pl.setPaintStroke(createPaint(true));
                        pl.requestRedraw();
                    }
                }
            }
            
            if (isSiddhantaMode && glowPolyline != null) {
                glowPolyline.requestRedraw();
            }
            animationHandler.postDelayed(this, 50);
        }
    };
    private void setupDropbox() {
        binding.btnIksToggle.setOnClickListener(v -> {
            isSiddhantaMode = !isSiddhantaMode;
            vibrate();
            calculateRoute();
            binding.btnIksToggle.setBackgroundTintList(ColorStateList.valueOf(isSiddhantaMode ? Color.parseColor("#44FF9933") : Color.parseColor("#22FF9933")));
        });
        binding.btnThemeToggle.setOnClickListener(v -> {
            int currentMode = AppCompatDelegate.getDefaultNightMode();
            boolean isNight = currentMode == AppCompatDelegate.MODE_NIGHT_YES;
            AppCompatDelegate.setDefaultNightMode(isNight ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES);
            updateMapStyle(!isNight);
        });
        binding.btnUnitsToggle.setOnClickListener(v -> {
            isMetric = !isMetric;
            vibrate();
            if (selectedPath != null) {
                updateTelemetry(selectedPath.getDistance() / 1000.0, (long)(selectedPath.getTime() / 60000.0));
                }
        });
        binding.btnRecalibrate.setOnClickListener(v -> {
            vibrateHeavy();
            stepCount = 0;
            binding.tvHoloSteps.setText(getString(R.string.steps_zero));
            Toast.makeText(this, "PDR RECALIBRATED", Toast.LENGTH_SHORT).show();
        });
        binding.btnPulseStart.setOnClickListener(v -> {
            if (endMarker != null && endPoint != null) {
                vibrateHeavy();
                playDeepBell();
                startNavigation();
                bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            } else {
                // Shake Animation
                v.animate().translationX(20f).setDuration(50).withEndAction(() -> 
                    v.animate().translationX(-20f).setDuration(50).withEndAction(() -> 
                        v.animate().translationX(0f).setDuration(50).start())).start();
                Toast.makeText(this, "Select a Sacred Destination First.", Toast.LENGTH_SHORT).show();
                vibrate();
            }
        });
        }
    private void updateTelemetry(double distanceKm, long minutes) {
        double displayDistance = isMetric ? distanceKm : (distanceKm / YOJANA_KM);
        String unit = isMetric ? "km" : "YJ";
        String distStr = String.format(Locale.US, "%.2f %s", displayDistance, unit);
        
        // Desantara: Longitude offset from Ujjain (75.7685)
        double desantara = (startPoint != null) ? (startPoint.longitude - UJJAIN_LONG) : 0;
        
        updateGhatiClockOnlyText();
        binding.tvHoloSteps.setText(getString(R.string.steps_value, stepCount));
        binding.tvHoloDesantara.setText(String.format(Locale.US, "DES: %.3f", desantara));
        // Using available header for live distance in this layout
        binding.tvHeaderNakshatra.setText(getString(R.string.dist_label, distStr));
    }
    private void updateGhatiClockOnlyText() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int min = cal.get(java.util.Calendar.MINUTE);
        int sec = cal.get(java.util.Calendar.SECOND);
        int totalSecondsSinceSunrise = (((hour - 6) * 3600) + (min * 60) + sec);
        if (totalSecondsSinceSunrise < 0) totalSecondsSinceSunrise += 86400;
        int ghati = totalSecondsSinceSunrise / 1440;
        int vighati = (totalSecondsSinceSunrise % 1440) / 24;
        binding.tvHeaderGhati.setText(String.format(Locale.US, "%02d:%02d G", ghati, vighati));
    }
    private boolean isMetric = false;
    private void updateMapStyle(boolean isDarkMode) {
        binding.mapView.setBackgroundColor(isDarkMode ? Color.parseColor("#121212") : Color.parseColor("#F5F5F5"));
        // Mapsforge Theme Swapping
        for (org.mapsforge.map.layer.Layer layer : binding.mapView.getLayerManager().getLayers()) {
            if (layer instanceof TileRendererLayer) {
                TileRendererLayer trl = (TileRendererLayer) layer;
                try {
                    // In a real production app, we would use a dedicated dark theme XML.
                    // Here we toggle between DEFAULT (Day) and a simulated Dark version 
                    // if available, or just re-render to catch the background change.
                    trl.setXmlRenderTheme(InternalRenderTheme.DEFAULT); 
                    trl.requestRedraw();
                } catch (Exception e) {
                    Log.e(TAG, "Theme swap failed", e);
                    }
                }
            }
        }
    private void showModeSelectionSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(MainActivity.this);
        ViewGroup contentRoot = findViewById(android.R.id.content);
        View view = getLayoutInflater().inflate(R.layout.layout_nischaya_bottom_sheet, contentRoot, false);
        dialog.setContentView(view);
        com.google.android.material.tabs.TabLayout tabAlgorithm = view.findViewById(R.id.tabAlgorithm);
        Button btnConfirm = view.findViewById(R.id.btnConfirmNischaya);
        // Pre-select tab
        if (isSiddhantaMode) {
            tabAlgorithm.selectTab(tabAlgorithm.getTabAt(1));
            }
        tabAlgorithm.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                isSiddhantaMode = tab.getPosition() == 1;
                calculateRoute(); // Refresh route visual on toggle
                }
            @Override public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
            @Override public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
        });
        btnConfirm.setOnClickListener(v -> {
            playDeepBell();
            dialog.dismiss();
            startNavigation();
        });
        dialog.show();
        }
    @Override
    protected void onResume() {
        super.onResume();
        animationHandler.removeCallbacks(animationRunnable);
        animationHandler.post(animationRunnable);
        updateGhatiClock();
        // Sensor registration
        if (isNavigating) {
            if (rotationSensor != null) {
                sensorManager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI);
                }
            if (stepDetectorSensor != null) {
                sensorManager.registerListener(sensorListener, stepDetectorSensor, SensorManager.SENSOR_DELAY_FASTEST);
                }
        } else if (rotationSensor != null) {
            sensorManager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI);
            }
        // Cell positioning and map initialization
        if (checkLocationPermissions()) {
            getInitialLocation();
            if (cellModule == null) {
                cellModule = new CellPositioningModule(MainActivity.this, (location, debugInfo) -> {
                    // Extract CID from debugInfo if possible, or use 0
                    int cid = 0;
                    try {
                        if (debugInfo.contains("CID:")) {
                            String cidStr = debugInfo.substring(debugInfo.indexOf("CID:") + 4).split(" ")[0];
                            cid = Integer.parseInt(cidStr);
                            }
                    } catch (Exception ignored) {}
                    snapToInitialLocation(location, cid);
                });
                }
            cellModule.startMonitoring();
        } else {
            requestLocationPermissions();
            }
        // Map engine initialization (Storage permission check)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                if (!isInitialized) startNavigationEngine();
            } else {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                }
        } else {
             if (!isInitialized) startNavigationEngine();
            }
        }
    @Override
    protected void onPause() {
        super.onPause();
        animationHandler.removeCallbacks(animationRunnable);
        binding.tvHeaderGhati.removeCallbacks(ghatiClockRunnable);
        if (sensorManager != null) {
            sensorManager.unregisterListener(sensorListener);
            }
        if (cellModule != null) {
            cellModule.stopMonitoring();
        }
        }
    private void getInitialLocation() {
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (tm == null) return;
        // Cold Start Fix: Immediate polling with a short delay retry
        pollCurrentTower(tm, 0);
        }
    private void pollCurrentTower(TelephonyManager tm, int retryCount) {
        try {
            if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
                }
            List<CellInfo> cellInfoList = tm.getAllCellInfo();
            boolean found = false;
            if (cellInfoList != null && !cellInfoList.isEmpty()) {
                for (CellInfo info : cellInfoList) {
                    if (info.isRegistered()) {
                        int mcc = -1, mnc = -1, lac = -1, cid = -1;
                        if (info instanceof CellInfoLte) {
                            CellInfoLte lte = (CellInfoLte) info;
                            mcc = lte.getCellIdentity().getMcc();
                            mnc = lte.getCellIdentity().getMnc();
                            lac = lte.getCellIdentity().getTac();
                            cid = lte.getCellIdentity().getCi();
                        } else if (info instanceof CellInfoGsm) {
                            CellInfoGsm gsm = (CellInfoGsm) info;
                            mcc = gsm.getCellIdentity().getMcc();
                            mnc = gsm.getCellIdentity().getMnc();
                            lac = gsm.getCellIdentity().getLac();
                            cid = gsm.getCellIdentity().getCid();
                        } else if (info instanceof CellInfoWcdma) {
                            CellInfoWcdma wcdma = (CellInfoWcdma) info;
                            mcc = wcdma.getCellIdentity().getMcc();
                            mnc = wcdma.getCellIdentity().getMnc();
                            lac = wcdma.getCellIdentity().getLac();
                            cid = wcdma.getCellIdentity().getCid();
                            }
                        if (cid != -1 && cid != Integer.MAX_VALUE) {
                            LatLong pos = TowerRepository.getInstance().getTowerLocation(mcc, mnc, lac, cid);
                            if (pos != null) {
                                snapToInitialLocation(pos, cid);
                                found = true;
                                break;
                                }
                            }
                        }
                    }
                }
            if (!found && retryCount < 3) {
                // Retry after 1 second if radio hasn't returned data yet
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> 
                    pollCurrentTower(tm, retryCount + 1), 1000);
                }
        } catch (SecurityException ignored) {}
        }
    private void snapToInitialLocation(LatLong pos, int cid) {
        runOnUiThread(() -> {
            if (isStartLocked) return; // Don't overwrite manual fix
            if (startMarker == null) {
                startPoint = pos;
                startMarker = new DraggableMarker(pos, true);
                binding.mapView.getLayerManager().getLayers().add(startMarker);
            } else {
                animateMarker(startMarker, startMarker.getLatLong(), pos);
                startPoint = pos;
                }
            binding.mapView.getModel().mapViewPosition.setCenter(pos);
            binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 16);
            startMarker.requestRedraw();
            Toast.makeText(MainActivity.this, "Siddhāntanav: Terrestrial Fix (Tower " + cid + ")", Toast.LENGTH_SHORT).show();
            binding.tvHoloDesantara.setText(String.format(Locale.US, "POSITION: TOWER-FIXED (%d)", cid));
            refreshLandmarkDistances();
        });
        }
    private void setupRouteStreamList() {
        if (binding.rvRouteStreams != null) {
            binding.rvRouteStreams.setLayoutManager(new LinearLayoutManager(this));
            }
        }
    private void setupARToggle() {
        binding.btnToggleAR.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                toggleARMode();
            } else {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.CAMERA}, 1002);
                }
        });
        }
    private void toggleARMode() {
        isARMode = !isARMode;
        androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams params = 
            (androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams) binding.mapView.getLayoutParams();
        if (isARMode) {
            startCamera();
            binding.previewView.setVisibility(View.VISIBLE);
            binding.arFilter.setVisibility(View.VISIBLE);
            binding.arOverlayView.setVisibility(View.VISIBLE);
            binding.arCrosshairLayout.setVisibility(View.VISIBLE);
            // PiP MapView Transition (Bottom Right Corner)
            params.width = (int) (140 * getResources().getDisplayMetrics().density);
            params.height = (int) (200 * getResources().getDisplayMetrics().density);
            params.setMargins(0, 0, (int) (16 * getResources().getDisplayMetrics().density), (int) (110 * getResources().getDisplayMetrics().density));
            params.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
            binding.mapView.setLayoutParams(params);
            binding.mapView.setAlpha(0.9f); 
            binding.btnToggleAR.setAlpha(1.0f);
            // Adjust UI for AR
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            if (selectedPath != null && startPoint != null) {
                List<PointList> alts = new ArrayList<>();
                for (ResponsePath p : currentPaths) if (p != selectedPath) alts.add(p.getPoints());
                binding.arOverlayView.setRoute(selectedPath.getPoints(), alts, startPoint.latitude, startPoint.longitude);
                displayMultipleRoutes(currentPaths); 
                }
        } else {
            binding.previewView.setVisibility(View.GONE);
            binding.arOverlayView.setVisibility(View.GONE);
            binding.arCrosshairLayout.setVisibility(View.GONE);
            // Revert MapView from PiP to Full Screen
            params.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
            params.setMargins(0, 0, 0, 0);
            params.gravity = android.view.Gravity.NO_GRAVITY;
            binding.mapView.setLayoutParams(params);
            binding.mapView.setAlpha(1.0f);
            binding.btnToggleAR.setAlpha(0.6f);
            if (selectedPath != null) displayMultipleRoutes(currentPaths);
            }
        }
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview);
            } catch (Exception e) {
                Log.e(TAG, "Camera Init Failed", e);
                }
        }, ContextCompat.getMainExecutor(this));
        }
    private void initializeCellTowerData() {
        cellTowerMap.put("101_201", new LatLong(17.3616, 78.4747)); // Charminar Area
        cellTowerMap.put("303_404", new LatLong(17.4483, 78.3915)); // Hitech City
        cellTowerMap.put("444_555", new LatLong(17.4483, 78.3915)); // Madhapur / Hitech
        // Populating Landmark Registry for specific towers
        List<Landmark> hitechLandmarks = new ArrayList<>();
        hitechLandmarks.add(new Landmark("Cyber Towers (Vedic Tech Hub)", new LatLong(17.4504, 78.3811)));
        hitechLandmarks.add(new Landmark("Shilparamam (Cultural Center)", new LatLong(17.4531, 78.3882)));
        hitechLandmarks.add(new Landmark("Mindspace Junction", new LatLong(17.4431, 78.3772)));
        landmarkRegistry.put("303_404", hitechLandmarks);
        landmarkRegistry.put("444_555", hitechLandmarks);
        List<Landmark> charminarLandmarks = new ArrayList<>();
        charminarLandmarks.add(new Landmark("Charminar (Main Gate)", new LatLong(17.3616, 78.4747)));
        charminarLandmarks.add(new Landmark("Mecca Masjid Entrance", new LatLong(17.3607, 78.4735)));
        landmarkRegistry.put("101_201", charminarLandmarks);
        }
    private TileRendererLayer trafficLayer;
    private boolean isTrafficEnabled = false;
    private void setupLayerControls() {
        binding.btnRecalibrate.setOnClickListener(v -> calibrateCompass());
        binding.btnThemeToggle.setOnClickListener(v -> {
            boolean isDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES;
            AppCompatDelegate.setDefaultNightMode(isDark ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES);
        });
        binding.btnUnitsToggle.setOnClickListener(v -> {
            isMetric = !isMetric;
            Toast.makeText(this, "Units: " + (isMetric ? "Kilometers" : "Yojanas"), Toast.LENGTH_SHORT).show();
        });
        binding.mapView.getModel().mapViewPosition.addObserver(() -> runOnUiThread(() -> {
            byte zoom = binding.mapView.getModel().mapViewPosition.getZoomLevel();
            if (zoom > 18.5) {
                binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 18);
                }
        }));
    }
    private void calibrateCompass() {
        Toast.makeText(this, "Compass Fixed. True North Calibrated.", Toast.LENGTH_SHORT).show();
        vibrate();
        }
    private void setupSiddhantaToggle() {
        binding.btnIksToggle.setOnClickListener(v -> {
            isSiddhantaMode = !isSiddhantaMode;
            updateMapStyle(isSiddhantaMode);
            binding.btnIksToggle.setBackgroundTintList(ColorStateList.valueOf(isSiddhantaMode ? Color.parseColor("#44FF9933") : Color.parseColor("#22FF9933")));
            Toast.makeText(this, isSiddhantaMode ? "Siddhanta Mode Active" : "Standard Mode Active", Toast.LENGTH_SHORT).show();
        });
    }
    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
                handleStep();
                }
            if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                float[] rotationMatrix = new float[9];
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                float[] orientation = new float[3];
                SensorManager.getOrientation(rotationMatrix, orientation);
                float bearing = (float) Math.toDegrees(orientation[0]);
                if (bearing < 0) bearing += 360;
                currentBearing = bearing;
                runOnUiThread(() -> {
                    updateCompassText(currentBearing);
                    if (isNavigating && navPointer != null) {
                        updateBigBlueChevron(currentBearing);
                        }
                    if (startMarker != null) {
                        startMarker.setRotation(currentBearing);
                        }
                    if (isARMode) {
                        binding.arOverlayView.updateRotation(currentBearing, 0, 0);
                        binding.arOverlayView.setAuspicious(isAuspiciousDirection());
                        }
                });
                }
            }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };
    private void handleStep() {
        if (!isNavigating || startPoint == null || endPoint == null) return;
        LatLong previousPoint = startPoint;
        // Task 3: PDR Movement Engine (No GPS)
        double stride = 0.75;
        double earthRadius = 6371000.0;
        double bearingRad = Math.toRadians(currentBearing);
        double oldLatRad = Math.toRadians(previousPoint.latitude);
        // Math: Calculate new Lat/Lon
        double newLat = previousPoint.latitude + (stride * Math.cos(bearingRad) / earthRadius) * (180.0 / Math.PI);
        double newLon = previousPoint.longitude + (stride * Math.sin(bearingRad) / (earthRadius * Math.cos(oldLatRad))) * (180.0 / Math.PI);
        LatLong nextPoint = new LatLong(newLat, newLon);
        stepCount++;
        runOnUiThread(() -> {
            if (navPointer != null) {
                animateMarker(navPointer, previousPoint, nextPoint);
                updateBigBlueChevron(currentBearing); 
                }
            float[] results = new float[1];
            android.location.Location.distanceBetween(nextPoint.latitude, nextPoint.longitude, endPoint.latitude, endPoint.longitude, results);
            float distM = results[0];
            double distKm = distM / 1000.0;
            long etaMin = (long) (distM / (1.4 * 60));
            updateTelemetry(distKm, etaMin);
            binding.mapView.getModel().mapViewPosition.setCenter(nextPoint);
        });
        startPoint = nextPoint;
        }
    private void updateCompassText(float bearing) {
        String[] directions = {"North (Kubera)", "North-East (Ishana)", "East (Indra)", "South-East (Agni)",
                               "South (Yama)", "South-West (Nirriti)", "West (Varuna)", "North-West (Vayu)"};
        int index = Math.round(((bearing + 360) % 360) / 45) % 8;
        // Updated to reflect bearing in some technical field if needed
        Log.d(TAG, "Current Direction: " + directions[index]);
        }
    private void toggleTrafficHeatmap() {
        isTrafficEnabled = !isTrafficEnabled;
        if (isTrafficEnabled) {
            Toast.makeText(this, "Simulated Traffic Heatmap Enabled", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Traffic Heatmap Disabled", Toast.LENGTH_SHORT).show();
            }
        }
    private void toggleIKSMarkers(boolean show) {
        for (Marker m : landmarkMarkers) binding.mapView.getLayerManager().getLayers().remove(m);
        landmarkMarkers.clear();
        iksLandmarkData.clear();
        if (show) {
            iksLandmarkData.add(new IKSMarkerData("Charminar", new LatLong(17.3616, 78.4747)));
            iksLandmarkData.add(new IKSMarkerData("Birla Mandir", new LatLong(17.4062, 78.4691)));
            iksLandmarkData.add(new IKSMarkerData("Golconda Fort", new LatLong(17.3833, 78.4011)));
            for (IKSMarkerData data : iksLandmarkData) {
                addIKSMarker(data);
                }
            Toast.makeText(this, "IKS Siddhanta Landmarks Loaded", Toast.LENGTH_SHORT).show();
            }
        }
    private void addIKSMarker(IKSMarkerData data) {
        Log.d(TAG, "Adding IKS Marker: " + data.name);
        Marker m = new Marker(data.position, null, 0, 0);
        updateMarkerVisual(m, data);
        landmarkMarkers.add(m);
        binding.mapView.getLayerManager().getLayers().add(m);
        }
    private void updateMarkerVisual(Marker m, IKSMarkerData data) {
        int size = 100; // Slightly larger to accommodate text
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint();
        p.setAntiAlias(true); 
        // Draw Traditional Shikara/Kalasha Icon
        p.setColor(Color.parseColor("#FF9933")); // Saffron
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(size/2f, 10); // Top point
        path.lineTo(size/4f, size * 0.6f);
        path.lineTo(size * 3/4f, size * 0.6f);
        path.close();
        c.drawPath(path, p);
        // Base of Shikara
        c.drawRect(size/3f, size * 0.6f, size * 2/3f, size * 0.8f, p);
        // Add Landmark Distance in Yojanas if startPoint is available
        if (startPoint != null) {
            double distKm = LatLongUtils.distance(startPoint, data.position) / 1000.0;
            double yojanas = distKm / YOJANA_KM;
            // Text Background for readability
            p.setColor(Color.argb(180, 255, 255, 255));
            c.drawRect(0, size * 0.8f, size, size, p);
            p.setColor(Color.parseColor("#855C33"));
            p.setTextSize(22);
            p.setFakeBoldText(true);
            p.setTextAlign(android.graphics.Paint.Align.CENTER);
            c.drawText(String.format(Locale.US, "%.1f yj", yojanas), size/2f, size - 5, p);
            }
        m.setBitmap(AndroidGraphicFactory.convertToBitmap(new BitmapDrawable(getResources(), b)));
        }
    private void refreshLandmarkDistances() {
        if (!isSiddhantaMode) return;
        for (int i = 0; i < iksLandmarkData.size(); i++) {
            if (i < landmarkMarkers.size()) {
                updateMarkerVisual(landmarkMarkers.get(i), iksLandmarkData.get(i));
                landmarkMarkers.get(i).requestRedraw();
                }
            }
        }
    private void setupBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(binding.nischayaDashboard);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        
        binding.cardShubhaMarga.setOnClickListener(v -> {
            isSiddhantaMode = true;
            updateMapStyle(true);
            Toast.makeText(this, "IKS Shubha Marga Selected", Toast.LENGTH_SHORT).show();
        });

        binding.cardNormalPath.setOnClickListener(v -> {
            isSiddhantaMode = false;
            updateMapStyle(false);
            Toast.makeText(this, "Standard Path Selected", Toast.LENGTH_SHORT).show();
        });
    }
    private void updateVisibleNakshatras() {
        String[] visible = {"Rohini (In View)", "Mrigashira (East)", "Punarvasu (East)"};
        binding.tvHeaderNakshatra.setText(getString(R.string.nakshatra_rohini));
        binding.lvVisibleNakshatras.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, visible) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                ((TextView)v).setTextColor(Color.parseColor("#00F3FF"));
                ((TextView)v).setTextSize(12);
                return v;
                }
        });
        }
    private void setupZoomControls() {
        // Zoom controls are now implicit in the modular UI or handled via gestures
        // Keeping methods for compatibility
        }
    private void fluidZoom(int delta) {
        byte currentZoom = binding.mapView.getModel().mapViewPosition.getZoomLevel();
        int targetZoom = currentZoom + delta;
        if (targetZoom > 19) targetZoom = 19;
        if (targetZoom < 12) targetZoom = 12;
        binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) targetZoom);
        }
    private void setupPermissionListeners() {
        binding.btnRecalibrate.setOnClickListener(v -> {
            vibrateHeavy();
            calibrateCompass();
        });
        binding.btnToggleAR.setOnClickListener(v -> {
            vibrateHeavy();
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                toggleARMode();
            } else {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.CAMERA}, 1002);
                }
        });
        binding.btnNavigate.setOnClickListener(v -> {
            vibrateHeavy();
            playStoneClink();
            if (startPoint != null && endPoint != null) {
                showModeSelectionSheet();
            } else {
                Toast.makeText(this, "Define route points first", Toast.LENGTH_SHORT).show();
                }
        });
        }
    private boolean checkLocationPermissions() {
        boolean base = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_WIFI_STATE) == PackageManager.PERMISSION_GRANTED;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base && ContextCompat.checkSelfPermission(this, android.Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED;
            }
        return base;
        }
    private void requestLocationPermissions() {
        List<String> perms = new ArrayList<>();
        perms.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        perms.add(android.Manifest.permission.READ_PHONE_STATE);
        perms.add(android.Manifest.permission.ACCESS_WIFI_STATE);
        perms.add(android.Manifest.permission.CHANGE_WIFI_STATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(android.Manifest.permission.NEARBY_WIFI_DEVICES);
            }
        ActivityCompat.requestPermissions(this, perms.toArray(new String[0]), PERMISSION_REQUEST_CODE);
        }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int res : grantResults) if (res != PackageManager.PERMISSION_GRANTED) allGranted = false;
            if (allGranted) detectCellTowerAndSetStart();
            else Toast.makeText(this, "Permissions required", Toast.LENGTH_SHORT).show();
        } else if (requestCode == 1002) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                toggleARMode();
            } else {
                Toast.makeText(this, "Camera permission required for AR", Toast.LENGTH_SHORT).show();
                }
            }
        }
    private void detectCellTowerAndSetStart() {
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (tm == null) return;
        binding.locatingOverlay.setVisibility(View.VISIBLE);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                    ActivityCompat.checkSelfPermission(this, android.Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                    binding.locatingOverlay.setVisibility(View.GONE);
                    return;
                    }
                // 1. Wi-Fi SSID Sniffing (Offline Check)
                if (wm != null) {
                    List<android.net.wifi.ScanResult> results = wm.getScanResults();
                    for (android.net.wifi.ScanResult res : results) {
                        String ssid = res.SSID.toLowerCase(Locale.ROOT);
                        if (ssid.contains("hitech") || ssid.contains("cyber") || ssid.contains("google") || 
                            ssid.contains("mindspace") || ssid.contains("pg")) {
                            setAutoStartPoint(new LatLong(17.4483, 78.3915)); // Hitech City Center
                            binding.tvHoloDesantara.setText(getString(R.string.position_wifi_fixed));
                            binding.locatingOverlay.setVisibility(View.GONE);
                            return;
                            }
                        }
                    }
                // 2. Multi-Cell Triangulation
                List<CellInfo> cellInfoList = tm.getAllCellInfo();
                if (cellInfoList != null && !cellInfoList.isEmpty()) {
                    double sumLat = 0, sumLon = 0;
                    int count = 0;
                    String primaryTowerKey = null;
                    // Sort by Signal Strength (Simplified: taking top 3)
                    for (CellInfo info : cellInfoList) {
                        int lac = -1, cid = -1;
                        // ... (same as before)
                        if (info instanceof CellInfoGsm) {
                            lac = ((CellInfoGsm) info).getCellIdentity().getLac();
                            cid = ((CellInfoGsm) info).getCellIdentity().getCid();
                        } else if (info instanceof CellInfoLte) {
                            lac = ((CellInfoLte) info).getCellIdentity().getTac();
                            cid = ((CellInfoLte) info).getCellIdentity().getCi();
                        } else if (info instanceof CellInfoWcdma) {
                            lac = ((CellInfoWcdma) info).getCellIdentity().getLac();
                            cid = ((CellInfoWcdma) info).getCellIdentity().getCid();
                            }
                        if (lac != -1 && cid != -1) {
                            String key = lac + "_" + cid;
                            if (primaryTowerKey == null) primaryTowerKey = key;
                            LatLong pos = getLatLngFromCellID(lac, cid);
                            if (pos != null) {
                                sumLat += pos.latitude;
                                sumLon += pos.longitude;
                                count++;
                                if (count >= 3) break;
                                }
                            }
                        }
                        if (count > 0) {
                            LatLong avgPos = new LatLong(sumLat / count, sumLon / count);
                            setAutoStartPoint(avgPos);
                            binding.tvHoloDesantara.setText(getString(R.string.position_tower_fixed));
                            // Check if we have specific landmarks for the primary tower
                            if (primaryTowerKey != null && landmarkRegistry.containsKey(primaryTowerKey)) {
                                showLandmarkBottomSheet(landmarkRegistry.get(primaryTowerKey));
                                }
                            binding.locatingOverlay.setVisibility(View.GONE);
                            return;
                            }
                        }
                    // 3. Fallback to Hitech City if LAC is in range (simplified logic)
                    setAutoStartPoint(new LatLong(17.4483, 78.3915)); 
                    binding.tvHoloDesantara.setText(getString(R.string.position_regional_fix));
                    showLandmarkBottomSheet(landmarkRegistry.get("303_404"));
            } catch (SecurityException e) { 
                Log.e(TAG, "Permission error", e); 
            } finally {
                binding.locatingOverlay.setVisibility(View.GONE);
                }
        }, 2000); // Simulated "Radar Scan" delay
        }
    private LatLong getLatLngFromCellID(int lac, int cid) {
        String key = lac + "_" + cid;
        if (cellTowerMap.containsKey(key)) return cellTowerMap.get(key);
        if (lac >= 100 && lac <= 999) return HYD_CENTER;
        return null;
        }
    private void loadLandmarksFromCSV() {
        new Thread(() -> {
            try {
                InputStream is = getAssets().open("priority_landmarks.csv");
                BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                String line;
                boolean first = true;
                while ((line = reader.readLine()) != null) {
                    if (first) { first = false; continue; }
                    String[] parts = line.split(",");
                    if (parts.length >= 5) {
                        String area = parts[0].trim();
                        String cell = parts[1].trim();
                        String name = parts[2].trim();
                        double lat = Double.parseDouble(parts[3].trim());
                        double lon = Double.parseDouble(parts[4].trim());
                        String key = area + "_" + cell;
                        if (!landmarkRegistry.containsKey(key)) {
                            landmarkRegistry.put(key, new ArrayList<>());
                            }
                        // Use the inner Landmark class which expects (String, LatLong)
                        landmarkRegistry.get(key).add(new Landmark(name, new LatLong(lat, lon)));
                        }
                    }
                reader.close();
            } catch (Exception e) {
                Log.e(TAG, "Error loading landmarks", e);
                }
        }).start();
        }
    private void showLandmarkBottomSheet(List<Landmark> landmarks) {
        LandmarkBottomSheet sheet = LandmarkBottomSheet.newInstance(landmarks);
        sheet.setOnLandmarkSelectedListener(this::snapStartToLandmark);
        sheet.show(getSupportFragmentManager(), "LandmarkSelection");
        }
    private void snapStartToLandmark(Landmark landmark) {
        LatLong pos = landmark.position;
        startPoint = pos;
        if (startMarker != null) {
            startMarker.setLatLong(pos);
            startMarker.setFixed(true); 
            startMarker.requestRedraw();
            }
        isStartLocked = true;
        binding.mapView.getModel().mapViewPosition.setCenter(pos);
        binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 18);
        vibrateHeavy();
        Toast.makeText(this, "Calibration Locked: " + landmark.name, Toast.LENGTH_SHORT).show();
        refreshLandmarkDistances();
        }
    private void setAutoStartPoint(LatLong pos) {
        if (isLocationFixed) return;
        if (startMarker != null) binding.mapView.getLayerManager().getLayers().remove(startMarker);
        startPoint = pos;
        startMarker = new DraggableMarker(pos, true);
        binding.mapView.getLayerManager().getLayers().add(startMarker);
        isStartLocked = true;
        binding.mapView.getModel().mapViewPosition.setCenter(pos);
        binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 17);
        vibrate();
        refreshLandmarkDistances();
        }
    private void initializeNavPointer() {
        // Task 1: Modern Destination Icon (60px Copper Ring)
        updateModernDestIcon();
        // Task 1: Big Blue Chevron (120px)
        updateBigBlueChevron(currentBearing);
        }
    private void updateModernDestIcon() {
        int size = (int) (60 * getResources().getDisplayMetrics().density); 
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float cx = size / 2f;
        float cy = size / 2f;
        
        long time = System.currentTimeMillis() % 4000;
        float rotation = (time / 4000.0f) * 360f;
        canvas.rotate(rotation, cx, cy);

        // Bronze Mandala Graphic (#CD7F32)
        p.setColor(Color.parseColor("#CD7F32"));
        p.setStyle(android.graphics.Paint.Style.STROKE);
        p.setStrokeWidth(3 * getResources().getDisplayMetrics().density);
        canvas.drawCircle(cx, cy, size * 0.4f, p);
        
        for (int i = 0; i < 12; i++) {
            canvas.rotate(30, cx, cy);
            canvas.drawLine(cx, cy - size * 0.4f, cx, cy - size * 0.25f, p);
        }
        
        p.setStyle(android.graphics.Paint.Style.FILL);
        canvas.drawCircle(cx, cy, size * 0.1f, p);
        
        org.mapsforge.core.graphics.Bitmap icon = AndroidGraphicFactory.convertToBitmap(new BitmapDrawable(getResources(), b));
        if (targetMarker == null) {
            targetMarker = new Marker(new LatLong(0, 0), icon, 0, 0);
        } else {
            targetMarker.setBitmap(icon);
            }
        }
    private void updateBigBlueChevron(float bearing) {
        int sizePx = (int) (46 * getResources().getDisplayMetrics().density); // ~140px on high density
        Bitmap b = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float cx = sizePx / 2f;
        float cy = sizePx / 2f;

        // "Breathing" Pulse Effect (Scale 1.0 to 1.15)
        long time = System.currentTimeMillis() % 2000;
        float pulseScale = 1.0f + 0.075f + 0.075f * (float) Math.sin((time * 2 * Math.PI / 2000.0) - Math.PI / 2);

        c.save();
        c.rotate(bearing, cx, cy);
        c.scale(pulseScale, pulseScale, cx, cy);
        
        // Premium Neon Blue Blade (#00CCFF)
        p.setColor(Color.parseColor("#00CCFF")); 
        p.setStyle(android.graphics.Paint.Style.FILL);
        p.setShadowLayer(20 * pulseScale, 0, 0, Color.parseColor("#00CCFF")); // Dynamic Shadow Glow
        
        android.graphics.Path path = new android.graphics.Path();
        float tip = cy - sizePx / 2.2f;
        float base = cy + sizePx / 3f;
        float notch = cy + sizePx / 10f;
        
        path.moveTo(cx, tip); 
        path.lineTo(cx - sizePx / 4f, base);
        path.lineTo(cx, notch); 
        path.lineTo(cx + sizePx / 4f, base);
        path.close();
        c.drawPath(path, p);
        c.restore();
        
        org.mapsforge.core.graphics.Bitmap navBitmap = AndroidGraphicFactory.convertToBitmap(new BitmapDrawable(getResources(), b));
        if (navPointer == null) {
            navPointer = new Marker(new LatLong(0, 0), navBitmap, 0, 0);
            binding.mapView.getLayerManager().getLayers().add(navPointer);
        } else {
            navPointer.setBitmap(navBitmap);
        }
        navPointer.requestRedraw();
    }
    private void setUIMode(boolean isNavigating) {
        this.isNavigating = isNavigating;
        // UI State Transition (Notch-Aware & Simple)
        binding.navActiveCard.setVisibility(isNavigating ? View.VISIBLE : View.GONE);
        binding.searchCard.setVisibility(isNavigating ? View.GONE : View.VISIBLE);
        binding.fabDropbox.setVisibility(isNavigating ? View.GONE : View.VISIBLE);
        if (isNavigating) {
            // Camera Lock: Zoom 18
            binding.mapView.getModel().mapViewPosition.setCenter(startPoint);
            binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 18);
            // PDR Sensor Activation
            sensorManager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
            sensorManager.registerListener(sensorListener, stepDetectorSensor, SensorManager.SENSOR_DELAY_FASTEST);
            sensorListenerOn = true;
            // Big Blue Chevron (120px equivalent)
            if (navPointer != null) {
                navPointer.setLatLong(startPoint);
                if (!binding.mapView.getLayerManager().getLayers().contains(navPointer)) {
                    binding.mapView.getLayerManager().getLayers().add(navPointer);
                    }
                updateBigBlueChevron(currentBearing);
                }
            // Minimalist Copper Ring Destination
            if (endPoint != null) {
                updateModernDestIcon(); // Re-creates if null
                targetMarker.setLatLong(endPoint);
                if (!binding.mapView.getLayerManager().getLayers().contains(targetMarker)) {
                    binding.mapView.getLayerManager().getLayers().add(targetMarker);
                    }
                }
            // Hide UI Background Noise
            if (startMarker != null) startMarker.setVisible(false);
            if (endMarker != null) endMarker.setVisible(false);
        } else {
            // Sensor Cleanup
            sensorManager.unregisterListener(sensorListener);
            sensorListenerOn = false;
            if (navPointer != null) binding.mapView.getLayerManager().getLayers().remove(navPointer);
            if (targetMarker != null) binding.mapView.getLayerManager().getLayers().remove(targetMarker);
            if (startMarker != null) startMarker.setVisible(true);
            if (endMarker != null) endMarker.setVisible(true);
            binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 15);
            clearRoutes();
            }
        }
    @SuppressLint("ClickableViewAccessibility")
    private void setupInteraction() {
        binding.btnNavigate.setOnClickListener(v -> {
            if (!isNavigating) {
                startNavigation();
            } else {
                stopNavigation();
                }
        });
        binding.btnSetDestination.setOnClickListener(v -> {
            if (targetMarker != null) {
                LatLong pos = targetMarker.getLatLong();
                setFixedEndMarker(pos);
                binding.mapView.getLayerManager().getLayers().remove(targetMarker);
                targetMarker = null;
                calculateRoute();
                vibrate();
            } else {
                Toast.makeText(this, "Tap map to select a target first", Toast.LENGTH_SHORT).show();
                }
        });
        final GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(@NonNull MotionEvent e) { return true; }
        });
        binding.mapView.setOnTouchListener((v, event) -> {
            if (isAnimating) return true;
            if (gestureDetector.onTouchEvent(event)) return true;
            if (isLocationFixed) return false;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                LatLong pos = binding.mapView.getMapViewProjection().fromPixels(event.getX(), event.getY());
                if (pos != null) {
                    setTargetMarker(pos);
                    }
                v.performClick();
                return true;
                }
            return false;
        });
        }
    private void startNavigation() {
        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "Define route points first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedPath == null || selectedPath.getPoints().isEmpty()) {
            Toast.makeText(this, "Select a path first", Toast.LENGTH_SHORT).show();
            return;
            }
        isNavigating = true;
        isLocationFixed = true; // Lock markers
        if (startMarker != null) startMarker.updateVisual();
        if (endMarker != null) endMarker.updateVisual();
        setUIMode(true);
        vibrateHeavy();
        playStoneClink();
        animateSanctifiedPath();
        // Initial Telemetry Update
        double distKm = selectedPath.getDistance() / 1000.0;
        updateTelemetry(distKm, (long)(distKm / (1.4 / 1000.0 * 60.0)));
        binding.navActiveCard.setVisibility(View.VISIBLE);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        }
    private void stopNavigation() {
        isNavigating = false;
        isLocationFixed = false;
        if (startMarker != null) startMarker.updateVisual();
        if (endMarker != null) endMarker.updateVisual();
        setUIMode(false);
        binding.navActiveCard.setVisibility(View.GONE);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        binding.btnNavigate.setText(getString(R.string.btn_nishchaya_start));
        }
    private void setTargetMarker(LatLong pos) {
        if (targetMarker != null) {
            binding.mapView.getLayerManager().getLayers().remove(targetMarker);
            }
        targetMarker = createCustomMarker(pos, android.R.drawable.ic_menu_mylocation);
        if (targetMarker != null) {
            binding.mapView.getLayerManager().getLayers().add(targetMarker);
            targetMarker.requestRedraw();
            }
        }
    private void setFixedEndMarker(LatLong pos) {
        if (endMarker != null) {
            binding.mapView.getLayerManager().getLayers().remove(endMarker);
            }
        endPoint = pos;
        endMarker = new DraggableMarker(pos, false);
        binding.mapView.getLayerManager().getLayers().add(endMarker);
        endMarker.requestRedraw();
        }
    private Marker createCustomMarker(LatLong latLong, int resourceId) {
        Drawable drawable = ResourcesCompat.getDrawable(getResources(), resourceId, null);
        if (drawable == null) return null;
        org.mapsforge.core.graphics.Bitmap bitmap = AndroidGraphicFactory.convertToBitmap(drawable);
        return new Marker(latLong, bitmap, 0, -bitmap.getHeight() / 2);
        }
    private void vibrate() {
        Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) v.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    private void vibrateHeavy() {
        Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) {
            v.vibrate(VibrationEffect.createWaveform(new long[]{0, 80, 50, 80}, -1));
            }
        }
    private void animateMarker(Marker marker, LatLong start, LatLong end) {
        ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(300);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            double lat = start.latitude + (end.latitude - start.latitude) * fraction;
            double lon = start.longitude + (end.longitude - start.longitude) * fraction;
            marker.setLatLong(new LatLong(lat, lon));
            marker.requestRedraw();
        });
        animator.start();
        }
    private File findMapFile() {
        File root = getExternalFilesDir(null);
        if (root == null) return null;
        File[] files = root.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().startsWith("map_data")) {
                    Log.d(TAG, "SYST_MAP_LOAD: Found path -> " + f.getAbsolutePath());
                    return f;
                }
            }
        }
        Log.e(TAG, "SYST_MAP_LOAD: No map data found in " + (root != null ? root.getAbsolutePath() : "null"));
        return null;
    }

    private void startNavigationEngine() {
        if (isInitialized) return;
        isInitialized = true;
        new Thread(() -> {
            try {
                File root = getExternalFilesDir(null);
                File mapFile = findMapFile();
                if (mapFile == null) {
                    runOnUiThread(() -> Toast.makeText(this, "Critical Error: Map Data Missing", Toast.LENGTH_LONG).show());
                    return;
                }
                
                File pbfFile = new File(root, "routing_data");
                File cacheDir = new File(root, "graph-cache");

                runOnUiThread(() -> {
                    binding.mapView.setClickable(true);
                    binding.mapView.getMapScaleBar().setVisible(false);
                    binding.mapView.setBuiltInZoomControls(false);
                    binding.mapView.getModel().mapViewPosition.setZoomLevelMax((byte) 19);
                    binding.mapView.getModel().mapViewPosition.setZoomLevelMin((byte) 12);
                    TileCache tileCache = AndroidUtil.createTileCache(this, "mapcache", binding.mapView.getModel().displayModel.getTileSize(), 1f, binding.mapView.getModel().frameBufferModel.getOverdrawFactor());
                    TileRendererLayer layer = new TileRendererLayer(tileCache, new MapFile(mapFile), binding.mapView.getModel().mapViewPosition, AndroidGraphicFactory.INSTANCE);
                    layer.setXmlRenderTheme(InternalRenderTheme.DEFAULT);
                    binding.mapView.getLayerManager().getLayers().add(layer);
                    binding.mapView.getModel().mapViewPosition.setCenter(CHARMINAR);
                    binding.mapView.getModel().mapViewPosition.setZoomLevel((byte) 15);
                });
                hopper = new GraphHopper();
                hopper.setOSMFile(pbfFile.getAbsolutePath());
                hopper.setGraphHopperLocation(cacheDir.getAbsolutePath());
                hopper.setProfiles(new Profile("foot").setVehicle("foot").setWeighting("fastest"));
                hopper.importOrLoad();
                runOnUiThread(() -> { if (checkLocationPermissions()) detectCellTowerAndSetStart(); });
            } catch (Exception e) { Log.e(TAG, "Init Failed", e); }
        }).start();
    }
    private void calculateRoute() {
        if (hopper == null) {
            runOnUiThread(() -> Toast.makeText(this, "Navigation engine is still loading", Toast.LENGTH_SHORT).show());
            return;
        }
        if (startPoint == null || endPoint == null) {
            runOnUiThread(() -> Toast.makeText(this, "Set start and destination first", Toast.LENGTH_SHORT).show());
            return;
        }
        new Thread(() -> {
            try {
                // Shortest Path (Standard)
                GHRequest reqShortest = new GHRequest(startPoint.latitude, startPoint.longitude, endPoint.latitude, endPoint.longitude)
                        .setProfile("foot")
                        .setAlgorithm(Parameters.Algorithms.DIJKSTRA_BI);
                GHResponse resShortest = hopper.route(reqShortest);
                // Shubha Marga (IKS Weighted) - We use ALT_ROUTE to get diverse paths then re-rank
                GHRequest reqIKS = new GHRequest(startPoint.latitude, startPoint.longitude, endPoint.latitude, endPoint.longitude)
                        .setProfile("foot")
                        .setAlgorithm(Parameters.Algorithms.ALT_ROUTE);
                reqIKS.getHints().putObject("algo.alternative_route.max_paths", 5);
                reqIKS.getHints().putObject("algo.alternative_route.max_weight_factor", 3.0);
                GHResponse resIKS = hopper.route(reqIKS);
                runOnUiThread(() -> {
                    List<ResponsePath> allPaths = new ArrayList<>();
                    if (!resShortest.hasErrors()) {
                        ResponsePath standard = resShortest.getBest();
                        // standard.getExtraInfo().put("path_name", "Standard Route");
                        allPaths.add(standard);
                        if (!isSiddhantaMode) {
                            selectedPath = standard;
                            }
                        }
                    if (!resIKS.hasErrors()) {
                        List<ResponsePath> iksPaths = resIKS.getAll();
                        // Re-rank based on Shubha Marga weighting
                        iksPaths.sort((p1, p2) -> Double.compare(calculateSacredScore(p1), calculateSacredScore(p2)));
                        for (int i = 0; i < Math.min(iksPaths.size(), 2); i++) {
                            ResponsePath p = iksPaths.get(i);
                            // p.getExtraInfo().put("path_name", i == 0 ? "Shubha Marga (Recommended)" : "Alternative Sacred Path");
                            allPaths.add(p);
                            }
                        if (isSiddhantaMode && !iksPaths.isEmpty()) {
                            selectedPath = iksPaths.get(0);
                            }
                        }
                    if (allPaths.isEmpty()) {
                        Toast.makeText(this, "No routes found", Toast.LENGTH_SHORT).show();
                        return;
                        }
                    currentPaths = allPaths;
                    displayMultipleRoutes(allPaths);
                    if (!isNavigating) {
                        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                        }
                });
            } catch (Exception e) {
                Log.e(TAG, "Routing error", e);
                }
        }).start();
        }
    private double calculateSacredScore(ResponsePath path) {
        PointList points = path.getPoints();
        if (points.size() < 2) return 0;
        double totalScore = 0;
        for (int i = 0; i < points.size() - 1; i++) {
            double segmentBearing = calculateBearing(
                new LatLong(points.getLat(i), points.getLon(i)),
                new LatLong(points.getLat(i+1), points.getLon(i+1))
            );
            double dist = LatLongUtils.distance(
                new LatLong(points.getLat(i), points.getLon(i)),
                new LatLong(points.getLat(i+1), points.getLon(i+1))
            );
            totalScore += calculateDirectionalWeight(segmentBearing) * dist;
            }
        return totalScore / path.getDistance();
        }
    private double calculateDirectionalWeight(double bearing) {
        int dayOfWeek = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK);
        double weight = 1.0;
        // Auspicious Mapping
        boolean isAuspicious = false;
        switch (dayOfWeek) {
            case java.util.Calendar.MONDAY:
            case java.util.Calendar.SATURDAY:
                if (bearing >= 45 && bearing < 135) isAuspicious = true; // East
                break;
            case java.util.Calendar.TUESDAY:
            case java.util.Calendar.WEDNESDAY:
                if (bearing >= 315 || bearing < 45) isAuspicious = true; // North
                break;
            case java.util.Calendar.THURSDAY:
                if (bearing >= 135 && bearing < 225) isAuspicious = true; // South
                break;
            case java.util.Calendar.FRIDAY:
            case java.util.Calendar.SUNDAY:
                if (bearing >= 225 && bearing < 315) isAuspicious = true; // West
                break;
            }
        if (isAuspicious) weight *= 0.7; // Preferred
        // Disha Shoola Penalty (Avoidance)
        boolean isShoola = false;
        if (dayOfWeek == java.util.Calendar.TUESDAY && (bearing >= 315 || bearing < 45)) isShoola = true; // Example: North on Tue
        if (isShoola) weight *= 5.0; // Penalty
        return weight;
        }
    private double getAuspiciousBearing() {
        String nakshatra = getApproximateNakshatra();
        // Simplified Vedic Mapping
        switch (nakshatra) {
            case "Rohini": case "Pushya": case "Ashwini": return 90; // East
            case "Mrigashira": case "Punarvasu": case "Ardra": return 0; // North
            case "Magha": return 270; // West
            case "Bharani": case "Krittika": return 180; // South
            default: return 90;
            }
        }
    private void displayMultipleRoutes(List<ResponsePath> paths) {
        clearRoutes();
        currentPaths = paths;
        if (paths.isEmpty()) return;
        selectedPath = paths.get(0);
        remainingDistanceMeters = selectedPath.getDistance();
        displayRouteInfo(selectedPath.getDistance(), selectedPath.getTime());
        // Update Route Stream List
        routeStreamAdapter = new RouteStreamAdapter(paths, this::selectRouteByIndex);
        binding.rvRouteStreams.setAdapter(routeStreamAdapter);
        for (int i = 0; i < paths.size(); i++) {
            ResponsePath path = paths.get(i);
            PointList points = path.getPoints();
            List<LatLong> allPoints = new ArrayList<>();
            for (int j = 0; j < points.size(); j++) {
                allPoints.add(new LatLong(points.getLat(j), points.getLon(j)));
                }
            boolean isIksPath = (i == 1 && paths.size() > 1); // Second path is Shubha Marga if 2 exist
            Polyline pl = createPolyline(isIksPath);
            pl.setPoints(allPoints);
            binding.mapView.getLayerManager().getLayers().add(pl);
            routePolylines.add(pl);
            }
        if (paths.size() > 1) {
            selectRouteByIndex(1); // Auto-select IKS path
        } else {
            selectRouteByIndex(0);
            }
        }
    private void selectRouteByIndex(int index) {
        if (index < 0 || index >= currentPaths.size()) return;
        // In the overhaul, routePolylines and currentPaths are indexed together
        if (index < routePolylines.size()) {
            selectRoute(routePolylines.get(index));
            }
        }
    private void clearRoutes() {
        for (Polyline p : routePolylines) binding.mapView.getLayerManager().getLayers().remove(p);
        routePolylines.clear();
        if (glowPolyline != null) {
            binding.mapView.getLayerManager().getLayers().remove(glowPolyline);
            glowPolyline = null;
            }
        }
    private void updateGlow(List<LatLong> points) {
        if (glowPolyline != null) binding.mapView.getLayerManager().getLayers().remove(glowPolyline);
        // Always show sacred glow for the selected path in this Vedic overhaul
        glowPolyline = new Polyline(createGlowPaint(), AndroidGraphicFactory.INSTANCE);
        binding.mapView.getLayerManager().getLayers().add(0, glowPolyline); 
        glowPolyline.setPoints(points);
        glowPolyline.requestRedraw();
        }
    private Paint createGlowPaint() {
        Paint paint = AndroidGraphicFactory.INSTANCE.createPaint();
        paint.setColor(Color.argb(140, Color.red(SACRED_GLOW), Color.green(SACRED_GLOW), Color.blue(SACRED_GLOW)));
        paint.setStrokeWidth(26f); // Thicker for sacred glow effect
        paint.setStyle(Style.STROKE);
        paint.setStrokeCap(Cap.ROUND);
        paint.setStrokeJoin(Join.ROUND);
        return paint;
        }
    private Polyline createPolyline(boolean isMain) {
        return new Polyline(createPaint(isMain), AndroidGraphicFactory.INSTANCE) {
            @Override public boolean onTap(LatLong tapLatLong, org.mapsforge.core.model.Point layerXY, org.mapsforge.core.model.Point tapXY) {
                if (isLocationFixed) return false;
                selectRoute(this);
                return true;
                }
        };
        }
    private Paint createPaint(boolean isIks) {
        Paint paint = AndroidGraphicFactory.INSTANCE.createPaint();
        int color = isIks ? Color.parseColor("#FF9933") : Color.parseColor("#B0BEC5"); // Neon Saffron vs Mist Grey
        paint.setStrokeWidth(isIks ? 28f : 14f); // Thick Neon Polyline
        paint.setColor(color);
        paint.setStyle(Style.STROKE);
        paint.setStrokeCap(Cap.ROUND);
        paint.setStrokeJoin(Join.ROUND);
        if (isIks) {
            // Flow effect phase calculation: 80 unit cycle (50 line, 30 gap)
            float cycle = 80f;
            float phase = (float) ((System.currentTimeMillis() % 1000) / 1000.0 * cycle);
            if (phase < 50) {
                paint.setDashPathEffect(new float[]{50 - phase, 30, phase, 0});
            } else {
                float gapPhase = phase - 50;
                paint.setDashPathEffect(new float[]{0, 30 - gapPhase, 50, gapPhase});
            }
        }
        return paint;
    }
    private boolean isAuspiciousDirection() {
        if (endPoint == null || startPoint == null) return false;
        double bearing = calculateBearing(startPoint, endPoint);
        String nakshatra = getApproximateNakshatra();
        // Vedic Logic: Map Nakshatra to Auspicious Direction (Dig-bala)
        if (bearing >= 45 && bearing < 135) { // East
            return nakshatra.equals("Rohini") || nakshatra.equals("Pushya") || nakshatra.equals("Ashwini");
        } else if (bearing >= 315 || bearing < 45) { // North
            return nakshatra.equals("Mrigashira") || nakshatra.equals("Punarvasu") || nakshatra.equals("Ardra");
        } else if (bearing >= 225 && bearing < 315) { // West
            return nakshatra.equals("Magha") || nakshatra.equals("Swati") || nakshatra.equals("Shatabhisha");
        } else if (bearing >= 135 && bearing < 225) { // South
            return nakshatra.equals("Bharani") || nakshatra.equals("Krittika") || nakshatra.equals("Moola");
        } else if (bearing >= 45 && bearing < 90) { // NE
            return nakshatra.equals("Revati");
        } else if (bearing >= 135 && bearing < 180) { // SE
            return nakshatra.equals("Chitra");
        } else if (bearing >= 225 && bearing < 270) { // SW
            return nakshatra.equals("Moola");
        } else if (bearing >= 315) { // NW
            return nakshatra.equals("Hastā");
        }
        return false;
        }
    private double calculateBearing(LatLong start, LatLong end) {
        double lat1 = Math.toRadians(start.latitude);
        double lon1 = Math.toRadians(start.longitude);
        double lat2 = Math.toRadians(end.latitude);
        double lon2 = Math.toRadians(end.longitude);
        double dLon = lon2 - lon1;
        double y = Math.sin(dLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
        }
    private void selectRoute(Polyline selectedPolyline) {
        int index = routePolylines.indexOf(selectedPolyline);
        if (index == -1) return;
        selectedPath = currentPaths.get(index);
        displayRouteInfo(selectedPath.getDistance(), selectedPath.getTime());
        if (routeStreamAdapter != null) {
            routeStreamAdapter.setSelectedIndex(index);
            }
        for (int i = 0; i < routePolylines.size(); i++) {
            Polyline p = routePolylines.get(i);
            boolean isSelected = (i == index);
            p.setPaintStroke(createPaint(isSelected));
            p.requestRedraw();
            if (isSelected) {
                updateGlow(p.getLatLongs());
                }
            }
        if (isARMode) {
            List<PointList> alts = new ArrayList<>();
            for (ResponsePath p : currentPaths) if (p != selectedPath) alts.add(p.getPoints());
            if (startPoint != null) {
                binding.arOverlayView.setRoute(selectedPath.getPoints(), alts, startPoint.latitude, startPoint.longitude);
            }
            }
        if (!isNavigating) {
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        vibrate();
        }
    private void displayRouteInfo(double dist, long time) {
        double distKm = dist / 1000.0;
        binding.tvDistanceKm.setText(String.format(Locale.US, "%.1f km", distKm));
        binding.tvYojanas.setText(String.format(Locale.US, "%.2f Yojanas", distKm / YOJANA_KM));
        long minutes = time / 60000;
        binding.tvEta.setText(getString(R.string.eta_minutes, minutes));
        updateTelemetry(distKm, minutes);
        updateIKSInsights(dist, startPoint);
        if (isARMode) {
            double yojanas = distKm / YOJANA_KM;
            binding.arOverlayView.setDistanceLabel(String.format(Locale.US, "%.2f Yojanas Left", yojanas));
            }
        }
    private void updateIKSInsights(double distanceMeters, LatLong start) {
        double distanceKm = distanceMeters / 1000.0;
        double yojanas = distanceKm / YOJANA_KM;
        binding.tvYojanas.setText(String.format(Locale.US, "%.2f YJ", yojanas));
        if (start != null) {
            double desantara = start.longitude - UJJAIN_LONG;
            binding.tvHoloDesantara.setText(String.format(Locale.US, "DES: %.4f (UJJ)", desantara));
            }
        String nakshatra = getApproximateNakshatra();
        binding.tvHeaderNakshatra.setText(String.format(Locale.US, "NAKSHATRA: %s", nakshatra.toUpperCase(Locale.ROOT)));
        // Update Star Map content or any other related insights
        updateStarMapInsights(nakshatra);
        checkDishaShoola();
        }
    private void updateStarMapInsights(String primaryNakshatra) {
        String[] visible = {
            primaryNakshatra + " (PRIMARY)",
            "MRIGASHIRA (TRANSIT)",
            "PUNARVASU (RISEN)",
            "ROHINI (DESCENDING)",
            "PUSHIA (ASCENDING)"
        };
        binding.lvVisibleNakshatras.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, visible) {
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                TextView tv = v.findViewById(android.R.id.text1);
                tv.setTextColor(Color.parseColor("#00F3FF"));
                tv.setTextSize(14);
                tv.setTypeface(android.graphics.Typeface.MONOSPACE);
                tv.setPadding(32, 16, 32, 16);
                return v;
                }
        });
        }
    private void checkDishaShoola() {
        if (startPoint == null || endPoint == null) return;
        int dayOfWeek = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK);
        double bearing = calculateBearing(startPoint, endPoint);
        String forbiddenDir = "";
        boolean isShoola = false;
        // Disha Shoola Logic
        if ((dayOfWeek == java.util.Calendar.MONDAY || dayOfWeek == java.util.Calendar.SATURDAY) && (bearing >= 45 && bearing < 135)) {
            forbiddenDir = "EAST"; isShoola = true;
        } else if ((dayOfWeek == java.util.Calendar.TUESDAY || dayOfWeek == java.util.Calendar.WEDNESDAY) && (bearing >= 315 || bearing < 45)) {
            forbiddenDir = "NORTH"; isShoola = true;
        } else if (dayOfWeek == java.util.Calendar.THURSDAY && (bearing >= 135 && bearing < 225)) {
            forbiddenDir = "SOUTH"; isShoola = true;
        } else if ((dayOfWeek == java.util.Calendar.FRIDAY || dayOfWeek == java.util.Calendar.SUNDAY) && (bearing >= 225 && bearing < 315)) {
            forbiddenDir = "WEST"; isShoola = true;
            }
        if (isShoola) {
            binding.tvHeaderTithi.setText(String.format("SHOOLA: %s (ABORT)", forbiddenDir));
            binding.tvHeaderTithi.setTextColor(Color.parseColor("#FF4444"));
            if (isNavigating) {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } else {
            binding.tvHeaderTithi.setText(getString(R.string.tithi_shukla_ashtami));
            binding.tvHeaderTithi.setTextColor(Color.parseColor("#BBFFFFFF"));
            }
        }
    private void updatePanchanga() {
        // Mock Panchanga data for Hyderabad
        String tithi = "Ekadashi";
        String nakshatra = getApproximateNakshatra();
        String yoga = "Siddhi";
        binding.tvHeaderNakshatra.setText(String.format("Nakshatra: %s", nakshatra));
        binding.tvHeaderTithi.setText(String.format("Tithi: %s | Yoga: %s", tithi, yoga));
        updateGhatiClock();
        }
    private final Runnable ghatiClockRunnable = this::updateGhatiClock;
    private void updateGhatiClock() {
        binding.tvHeaderGhati.removeCallbacks(ghatiClockRunnable);
        // 1 Ghati = 24 minutes. Calculation from Sunrise (approx 6:00 AM)
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int min = cal.get(java.util.Calendar.MINUTE);
        int sec = cal.get(java.util.Calendar.SECOND);
        int totalSecondsSinceSunrise = (((hour - 6) * 3600) + (min * 60) + sec);
        if (totalSecondsSinceSunrise < 0) totalSecondsSinceSunrise += 86400; // Wrap around (24h)
        // 1 Ghati = 1440 seconds (24 min)
        // 1 Vighati = 24 seconds
        int ghati = totalSecondsSinceSunrise / 1440;
        int vighati = (totalSecondsSinceSunrise % 1440) / 24;
        int subVighati = (totalSecondsSinceSunrise % 24); // Remaining seconds
        binding.tvHeaderGhati.setText(String.format(Locale.US, "%02d:%02d:%02d G", ghati, vighati, subVighati));
        // Update every 1 Vighati (24 seconds) as requested
        binding.tvHeaderGhati.postDelayed(ghatiClockRunnable, 24000);
        }
    private String getApproximateNakshatra() {
        String[] nakshatras = {"Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha"};
        int dayOfYear = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR);
        return nakshatras[dayOfYear % nakshatras.length];
        }
    private void animateRoutePath(Polyline polyline, List<LatLong> allPoints) {
        isAnimating = true;
        ValueAnimator animator = ValueAnimator.ofInt(1, allPoints.size());
        animator.setDuration(2000);
        animator.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        animator.addUpdateListener(animation -> {
            int count = (int) animation.getAnimatedValue();
            if (count > allPoints.size()) count = allPoints.size();
            polyline.setPoints(allPoints.subList(0, count));
            polyline.requestRedraw();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                isAnimating = false;
                if (polyline == routePolylines.get(0)) {
                    if (endMarker != null) endMarker.startBounceAnimation();
                    Toast.makeText(MainActivity.this, "Nishchaya: Path Revealed", Toast.LENGTH_SHORT).show();
                    vibrate();
                    playDeepBell();
                    playHapticFeedback();
                    }
                }
        });
        animator.start();
        }
    private void playHapticFeedback() {
        View decorView = getWindow().getDecorView();
        decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
    private void playStoneClink() {
        // Log.d(TAG, "playStoneClink requested but audio files are missing");
        }
    private void playDeepBell() {
        vibrateHeavy();
        Log.d(TAG, "Playing Deep Bell Sound");
        }
    private void animateSanctifiedPath() {
        if (glowPolyline == null || currentPaths.isEmpty()) return;
        PointList pointList = selectedPath.getPoints();
        List<LatLong> points = new ArrayList<>();
        for (int i = 0; i < pointList.size(); i++) {
            points.add(new LatLong(pointList.getLat(i), pointList.getLon(i)));
            }
        // Golden Flame Animation (Sanctified Path)
        ValueAnimator flameAnimator = ValueAnimator.ofFloat(0f, 1f);
        flameAnimator.setDuration(2000);
        flameAnimator.addUpdateListener(animation -> {
            float progress = (float) animation.getAnimatedValue();
            int count = (int) (progress * points.size());
            if (count > 0 && count <= points.size()) {
                glowPolyline.setPoints(points.subList(0, count));
                glowPolyline.requestRedraw();
                }
        });
        flameAnimator.start();
        }
    private void zoomToFit(double minLat, double maxLat, double minLon, double maxLon) {
        org.mapsforge.core.model.BoundingBox bb = new org.mapsforge.core.model.BoundingBox(minLat, minLon, maxLat, maxLon);
        org.mapsforge.core.model.Dimension dimension = binding.mapView.getDimension();
        if (dimension == null) return;
        int paddingPx = (int) (120 * getResources().getDisplayMetrics().density);
        org.mapsforge.core.model.Dimension paddedDimension = new org.mapsforge.core.model.Dimension(Math.max(100, dimension.width - 2 * paddingPx), Math.max(100, dimension.height - 2 * paddingPx));
        byte zoomLevel = LatLongUtils.zoomForBounds(paddedDimension, bb, binding.mapView.getModel().displayModel.getTileSize());
        if (zoomLevel > 18) zoomLevel = 18;
        binding.mapView.getModel().mapViewPosition.setCenter(bb.getCenterPoint());
        binding.mapView.getModel().mapViewPosition.setZoomLevel(zoomLevel);
        }
    private class DraggableMarker extends Marker {
        final boolean isStart;
        boolean isFixed = false;
        float bounceOffset = 0f;
        float rotation = 0f;
        DraggableMarker(LatLong ll, boolean start) { 
            super(ll, null, 0, 0); 
            this.isStart = start; 
            if (isStart) {
                setHorizontalOffset(0);
                setVerticalOffset(0);
                }
            updateVisual(); 
            }
        public void setRotation(float rotation) {
            this.rotation = rotation;
            updateVisual();
            requestRedraw();
            }
        public void setFixed(boolean fixed) { 
            this.isFixed = fixed; 
            updateVisual(); 
            }
        public void startBounceAnimation() {
            ValueAnimator animator = ValueAnimator.ofFloat(0f, -40f, 0f);
            animator.setDuration(600);
            animator.setInterpolator(new android.view.animation.BounceInterpolator());
            animator.addUpdateListener(animation -> {
                bounceOffset = (float) animation.getAnimatedValue();
                updateVisual();
                requestRedraw();
            });
            animator.start();
            }
        void updateVisual() {
            float scale = getResources().getDisplayMetrics().density;
            if (isStart) {
                int sizePx = (int) (12 * scale); 
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas c = new android.graphics.Canvas(b);
                android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                p.setColor(Color.WHITE);
                p.setStyle(android.graphics.Paint.Style.FILL);
                c.drawCircle(sizePx/2f, sizePx/2f, sizePx/2f, p);
                p.setColor(Color.parseColor("#00CCFF"));
                c.drawCircle(sizePx/2f, sizePx/2f, sizePx/3f, p);
                setBitmap(AndroidGraphicFactory.convertToBitmap(new android.graphics.drawable.BitmapDrawable(getResources(), b)));
            } else {
                // The Destination: A rotating Copper Mandala
                int sizePx = (int) (24 * scale); 
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas c = new android.graphics.Canvas(b);
                android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                float cx = sizePx / 2f;
                float cy = sizePx / 2f;
                long time = System.currentTimeMillis() % 5000;
                float rot = (time / 5000.0f) * 360f;
                c.rotate(rot, cx, cy);
                // Copper Mandala Design (#B87333)
                p.setColor(Color.parseColor("#B87333")); 
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(2 * scale);
                c.drawCircle(cx, cy, sizePx / 2.5f, p);
                for(int i=0; i<8; i++) {
                    c.rotate(45, cx, cy);
                    c.drawLine(cx, cy - sizePx/2.5f, cx, cy - sizePx/4f, p);
                    }
                p.setStyle(android.graphics.Paint.Style.FILL);
                c.drawCircle(cx, cy, sizePx / 8f, p);
                setBitmap(AndroidGraphicFactory.convertToBitmap(new android.graphics.drawable.BitmapDrawable(getResources(), b)));
                }
            }
        @Override public boolean onLongPress(LatLong tapLatLong, org.mapsforge.core.model.Point layerXY, org.mapsforge.core.model.Point tapXY) {
            if (isLocationFixed || (isStart && isStartLocked)) return false;
            org.mapsforge.core.model.Point mPos = binding.mapView.getMapViewProjection().toPixels(getLatLong());
            if (mPos != null && Math.hypot(mPos.x - tapXY.x, mPos.y - tapXY.y) < 100) { draggingMarker = this; vibrate(); return true; }
            return false;
            }
        }
    @Override
    protected void onDestroy() {
        animationHandler.removeCallbacks(animationRunnable);
        if (binding != null) {
            binding.tvHeaderGhati.removeCallbacks(ghatiClockRunnable);
            if (binding.mapView != null) {
                binding.mapView.destroyAll();
            }
        }
        if (cellModule != null) {
            cellModule.stopMonitoring();
        }
        if (hopper != null) {
            hopper.close();
        }
        super.onDestroy();
    }
}


