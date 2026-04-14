package com.example.iksnavigationapp;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.config.Profile;
import com.graphhopper.util.PointList;

import org.mapsforge.core.graphics.Cap;
import org.mapsforge.core.graphics.Join;
import org.mapsforge.core.graphics.Paint;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.util.AndroidUtil;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.datastore.MapDataStore;
import org.mapsforge.map.layer.cache.TileCache;
import org.mapsforge.map.layer.overlay.Marker;
import org.mapsforge.map.layer.overlay.Polyline;
import org.mapsforge.map.layer.renderer.TileRendererLayer;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.rendertheme.InternalRenderTheme;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hyderabad IKS Navigation - Fresh Start Implementation
 * GraphHopper 7.0 + Mapsforge + Draggable Markers
 */
public class MainActivity extends AppCompatActivity {

    private enum Mode { NONE, START, END }
    private Mode selectionMode = Mode.NONE;

    private MapView mapView;
    private TextView tvStatus, tvProgressPercent;
    private ProgressBar progressBar;
    private View bottomBar, permissionOverlay;
    private FloatingActionButton fabNavigate;

    private GraphHopper hopper;
    private LatLong startPoint, endPoint;
    private DraggableMarker startMarker, endMarker;
    private DraggableMarker draggingMarker = null;
    private Polyline routePolyline;
    
    private boolean isInitialized = false;
    private static final LatLong CHARMINAR = new LatLong(17.3616, 78.4747);
    private static final String TAG = "HyderabadNav";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidGraphicFactory.createInstance(getApplication());
        setContentView(R.layout.activity_main);

        // Bind Views
        mapView = findViewById(R.id.mapView);
        tvStatus = findViewById(R.id.tvStatus);
        tvProgressPercent = findViewById(R.id.tvProgressPercent);
        progressBar = findViewById(R.id.importProgressBar);
        bottomBar = findViewById(R.id.bottomBar);
        fabNavigate = findViewById(R.id.fabNavigate);
        permissionOverlay = findViewById(R.id.permissionOverlay);

        findViewById(R.id.btnGrantPermission).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        });

        findViewById(R.id.btnSetStart).setOnClickListener(v -> {
            selectionMode = Mode.START;
            Toast.makeText(this, "Tap to place START marker", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnSetEnd).setOnClickListener(v -> {
            selectionMode = Mode.END;
            Toast.makeText(this, "Tap to place END marker", Toast.LENGTH_SHORT).show();
        });

        fabNavigate.setOnClickListener(v -> {
            if (startPoint != null && endPoint != null) calculateRoute();
            else Toast.makeText(this, "Set START and END points first", Toast.LENGTH_SHORT).show();
        });

        setupInteraction();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                permissionOverlay.setVisibility(View.GONE);
                if (!isInitialized) startNavigationEngine();
            } else {
                permissionOverlay.setVisibility(View.VISIBLE);
            }
        }
    }

    private void startNavigationEngine() {
        if (isInitialized) return;
        isInitialized = true;

        new Thread(() -> {
            try {
                File root = getExternalFilesDir(null);
                File mapFile = new File(root, "map_data.map");
                File pbfFile = new File(root, "routing_data.pbf");
                File cacheDir = new File(root, "graph-cache");

                if (!mapFile.exists() || !pbfFile.exists()) {
                    updateStatus("Error: Required files missing!", Color.RED);
                    return;
                }

                // 1. Setup Mapsforge
                runOnUiThread(() -> {
                    mapView.setClickable(true);
                    mapView.setBuiltInZoomControls(true);
                    TileCache tileCache = AndroidUtil.createTileCache(this, "mapcache",
                            mapView.getModel().displayModel.getTileSize(), 1f,
                            mapView.getModel().frameBufferModel.getOverdrawFactor());
                    MapDataStore store = new MapFile(mapFile);
                    TileRendererLayer layer = new TileRendererLayer(tileCache, store,
                            mapView.getModel().mapViewPosition, AndroidGraphicFactory.INSTANCE);
                    layer.setXmlRenderTheme(InternalRenderTheme.DEFAULT);
                    mapView.getLayerManager().getLayers().add(layer);
                    mapView.getModel().mapViewPosition.setCenter(CHARMINAR);
                    mapView.getModel().mapViewPosition.setZoomLevel((byte) 16);
                });

                // 2. Setup GraphHopper 7.0
                updateProgress(20, "Configuring Routing...");
                hopper = new GraphHopper();
                hopper.setOSMFile(pbfFile.getAbsolutePath());
                hopper.setGraphHopperLocation(cacheDir.getAbsolutePath());
                
                // Pedestrian Profile
                Profile profile = new Profile("foot").setVehicle("foot").setWeighting("fastest");
                hopper.setProfiles(profile);
                
                // Fast Init: CH is disabled by default in 7.0 if no CHProfiles are added.
                // This replaces the old setCHEnabled(false) call.

                updateProgress(50, "Importing Hyderabad Data...");
                hopper.importOrLoad();
                
                updateProgress(100, "Done");

                runOnUiThread(() -> {
                    tvStatus.setText("Hyderabad IKS Engine Ready");
                    tvStatus.setTextColor(Color.GREEN);
                    progressBar.setVisibility(View.GONE);
                    tvProgressPercent.setVisibility(View.GONE);
                    bottomBar.setVisibility(View.VISIBLE);
                    fabNavigate.setVisibility(View.VISIBLE);
                    Toast.makeText(this, "Hyderabad IKS Engine Ready", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                Log.e(TAG, "Initialization Failed", e);
                updateStatus("Engine Failed: " + e.getMessage(), Color.RED);
            }
        }).start();
    }

    private void updateStatus(String msg, int color) {
        runOnUiThread(() -> {
            tvStatus.setText(msg);
            tvStatus.setTextColor(color);
        });
    }

    private void updateProgress(int progress, String msg) {
        runOnUiThread(() -> {
            progressBar.setProgress(progress);
            tvProgressPercent.setText(progress + "% - " + msg);
        });
    }

    private void calculateRoute() {
        new Thread(() -> {
            try {
                updateStatus("Calculating Route...", Color.CYAN);
                GHRequest req = new GHRequest(startPoint.latitude, startPoint.longitude, endPoint.latitude, endPoint.longitude)
                        .setProfile("foot").setLocale(Locale.US);
                GHResponse res = hopper.route(req);
                
                runOnUiThread(() -> {
                    if (!res.hasErrors()) {
                        drawRoute(res.getBest().getPoints());
                        updateStatus("Hyderabad IKS Engine Ready", Color.GREEN);
                    } else {
                        Toast.makeText(this, "Route Error: " + res.getErrors().get(0).getMessage(), Toast.LENGTH_LONG).show();
                        updateStatus("Routing Error", Color.YELLOW);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Routing failed", e);
            }
        }).start();
    }

    private void drawRoute(PointList points) {
        if (routePolyline != null) mapView.getLayerManager().getLayers().remove(routePolyline);
        
        Paint paint = AndroidGraphicFactory.INSTANCE.createPaint();
        paint.setColor(Color.RED);
        paint.setStrokeWidth(12);
        paint.setStyle(Style.STROKE);
        paint.setStrokeCap(Cap.ROUND);
        paint.setStrokeJoin(Join.ROUND);
        
        routePolyline = new Polyline(paint, AndroidGraphicFactory.INSTANCE);
        List<LatLong> list = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            list.add(new LatLong(points.getLat(i), points.getLon(i)));
        }
        routePolyline.setPoints(list);
        mapView.getLayerManager().getLayers().add(routePolyline);
    }

    private void setupInteraction() {
        mapView.setOnTouchListener((v, event) -> {
            // Handle Dragging
            if (draggingMarker != null) {
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    LatLong pos = mapView.getMapViewProjection().fromPixels(event.getX(), event.getY());
                    draggingMarker.setLatLong(pos);
                    draggingMarker.requestRedraw();
                    return true;
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (draggingMarker.isStart) startPoint = draggingMarker.getLatLong();
                    else endPoint = draggingMarker.getLatLong();
                    draggingMarker = null;
                    if (routePolyline != null) mapView.getLayerManager().getLayers().remove(routePolyline);
                    v.performClick();
                    return true;
                }
            }
            // Handle Placing New Markers
            if (event.getAction() == MotionEvent.ACTION_UP && selectionMode != Mode.NONE) {
                LatLong pos = mapView.getMapViewProjection().fromPixels(event.getX(), event.getY());
                if (selectionMode == Mode.START) {
                    if (startMarker != null) mapView.getLayerManager().getLayers().remove(startMarker);
                    startPoint = pos;
                    startMarker = new DraggableMarker(pos, true);
                    mapView.getLayerManager().getLayers().add(startMarker);
                } else if (selectionMode == Mode.END) {
                    if (endMarker != null) mapView.getLayerManager().getLayers().remove(endMarker);
                    endPoint = pos;
                    endMarker = new DraggableMarker(pos, false);
                    mapView.getLayerManager().getLayers().add(endMarker);
                }
                selectionMode = Mode.NONE;
                if (routePolyline != null) mapView.getLayerManager().getLayers().remove(routePolyline);
                v.performClick();
                return true;
            }
            return false;
        });
    }

    private class DraggableMarker extends Marker {
        final boolean isStart;
        DraggableMarker(LatLong ll, boolean start) {
            super(ll, null, 0, 0);
            this.isStart = start;
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(60, 60, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c = new android.graphics.Canvas(b);
            android.graphics.Paint p = new android.graphics.Paint();
            p.setColor(start ? Color.GREEN : Color.RED);
            p.setAntiAlias(true);
            c.drawCircle(30, 30, 25, p);
            setBitmap(AndroidGraphicFactory.convertToBitmap(new android.graphics.drawable.BitmapDrawable(getResources(), b)));
        }
        @Override public boolean onLongPress(LatLong tapLatLong, org.mapsforge.core.model.Point layerXY, org.mapsforge.core.model.Point tapXY) {
            org.mapsforge.core.model.Point mPos = mapView.getMapViewProjection().toPixels(getLatLong());
            if (mPos != null && Math.hypot(mPos.x - tapXY.x, mPos.y - tapXY.y) < 100) {
                draggingMarker = this;
                return true;
            }
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        if (mapView != null) mapView.destroyAll();
        if (hopper != null) hopper.close();
        super.onDestroy();
    }
}
