package com.example.iksnavigationapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.graphhopper.util.PointList;

import java.util.ArrayList;
import java.util.List;

public class AROverlayView extends View {
    private Paint textPaint;
    private Paint linePaint;
    private Paint glowPaint;
    private Paint iksHudPaint;
    private Paint starPaint;
    private Paint whiteLinePaint;
    private Paint saffronPaint;
    private Paint goldLinePaint;
    private Path routePath;
    private Path altRoutePath;
    private List<PointList> altRoutes;
    private PointList routePoints;
    private float animationProgress = 0f;
    private String distanceLabel = "";
    private float glowPulse = 0f;
    private long lastPulseUpdate = 0;
    private float azimuth = 0f;
    private float[] lowPassAzimuth = new float[]{0f};
    private double currentLat, currentLon;
    private boolean isMainAuspicious = false;

    private static final float ALPHA = 0.15f;
    private static final double UJJAIN_LON = 75.7685;
    private static final double YOJANA_KM = 8.0;

    private static final String[] DIK_PALAKAS = {
        "Kubera", "Ishana", "Indra", "Agni", "Yama", "Nirriti", "Varuna", "Vayu"
    };

    private static final String[] VEDIC_DIRECTIONS = {
        "North", "North-East", "East", "South-East", "South", "South-West", "West", "North-West"
    };

    private static final String[] NAKSHATRAS = {
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", 
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha",
        "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    };

    private static final String[] RASHIS = {
        "Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya",
        "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena"
    };

    public AROverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private Paint crosshairPaint;
    private float cornerRadius = 40f;

    private void init() {
        textPaint = new Paint();
        textPaint.setColor(Color.parseColor("#5D5D5D")); // Stone Inscription Color
        textPaint.setTextSize(40);
        textPaint.setAntiAlias(true);
        textPaint.setTypeface(android.graphics.Typeface.SERIF); // Sanskrit-inspired Serif

        linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#1A73E8")); // Technical Blue
        linePaint.setStrokeWidth(18);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setAntiAlias(true);

        crosshairPaint = new Paint();
        crosshairPaint.setColor(Color.parseColor("#44B22222")); // Sindoor Red Low Alpha
        crosshairPaint.setStrokeWidth(2);
        crosshairPaint.setStyle(Paint.Style.STROKE);
        crosshairPaint.setAntiAlias(true);

        altRoutePath = new Path();
        Paint altPaint = new Paint(linePaint);
        altPaint.setColor(Color.parseColor("#2F4F4F")); // Ink Charcoal
        altPaint.setStrokeWidth(12);
        altPaint.setAlpha(200);

        glowPaint = new Paint(linePaint);
        glowPaint.setColor(Color.parseColor("#FFD700")); // Sacred Golden Glow
        glowPaint.setStrokeWidth(32);
        glowPaint.setAlpha(120);

        iksHudPaint = new Paint();
        iksHudPaint.setColor(Color.parseColor("#FF8C00")); // Burnt Saffron
        iksHudPaint.setTextSize(60);
        iksHudPaint.setAntiAlias(true);
        iksHudPaint.setFakeBoldText(true);
        iksHudPaint.setTypeface(android.graphics.Typeface.SERIF);
        iksHudPaint.setShadowLayer(10, 0, 0, Color.parseColor("#B22222"));

        starPaint = new Paint();
        starPaint.setColor(Color.parseColor("#FFD700")); // Gold Mandalas
        starPaint.setAntiAlias(true);
        starPaint.setStyle(Paint.Style.STROKE);
        starPaint.setStrokeWidth(2);

        whiteLinePaint = new Paint();
        whiteLinePaint.setColor(Color.parseColor("#D2B48C")); // Parchment line
        whiteLinePaint.setStrokeWidth(1);
        whiteLinePaint.setAlpha(100);

        saffronPaint = new Paint();
        saffronPaint.setColor(Color.parseColor("#FF8C00"));
        saffronPaint.setStyle(Paint.Style.FILL);
        saffronPaint.setAntiAlias(true);

        goldLinePaint = new Paint();
        goldLinePaint.setColor(Color.parseColor("#FFD700"));
        goldLinePaint.setStrokeWidth(8);
        goldLinePaint.setAntiAlias(true);

        routePath = new Path();
    }

    public void updateRotation(float az, float pitch, float roll) {
        // Apply Low-Pass Filter
        lowPassAzimuth[0] = lowPassAzimuth[0] + ALPHA * (az - lowPassAzimuth[0]);
        this.azimuth = lowPassAzimuth[0];
        invalidate();
    }
    
    private float[] cachedMainBearings;
    private List<float[]> cachedAltBearings;

    public void setRoute(PointList main, List<PointList> alts, double lat, double lon) {
        this.routePoints = main;
        this.altRoutes = alts;
        this.currentLat = lat;
        this.currentLon = lon;
        this.animationProgress = 0f;
        this.routePath = new Path();

        // Pre-calculate bearings to optimize onDraw loop
        if (main != null) {
            cachedMainBearings = new float[main.size()];
            for (int i = 0; i < main.size(); i++) {
                cachedMainBearings[i] = (float) bearing(lat, lon, main.getLat(i), main.getLon(i));
            }
        }
        if (alts != null) {
            cachedAltBearings = new ArrayList<>();
            for (PointList alt : alts) {
                float[] b = new float[alt.size()];
                for (int i = 0; i < alt.size(); i++) {
                    b[i] = (float) bearing(lat, lon, alt.getLat(i), alt.getLon(i));
                }
                cachedAltBearings.add(b);
            }
        }
        invalidate();
    }

    public void setDistanceLabel(String label) {
        this.distanceLabel = label;
    }

    public void setAuspicious(boolean auspicious) {
        this.isMainAuspicious = auspicious;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();

        long now = System.currentTimeMillis();
        if (lastPulseUpdate != 0) glowPulse += (now - lastPulseUpdate) / 1000f;
        lastPulseUpdate = now;

        if (animationProgress < 1.0f) animationProgress += 0.01f;

        // Draw Technical Crosshairs & Corner Borders
        drawTechnicalHUD(canvas, width, height);

        // 1. Vedic Star Map & Nakshatras
        drawStarMap(canvas, width, height);

        // 2. Surya Spashta & Ujjain Meridian
        drawSuryaSpashta(canvas, width, height);
        drawUjjainMeridian(canvas, width, height);

        // 3. Ashta Dikpālaka HUD
        drawDikpalakaHUD(canvas, width, height);

        // 4. Ground Routes (Main & Alternates)
        drawARRoutes(canvas, width, height);

        // 5. Distance Countdown Label
        if (!distanceLabel.isEmpty()) {
            textPaint.setTextSize(50);
            textPaint.setColor(Color.parseColor("#00F3FF"));
            canvas.drawText(distanceLabel, width / 2f - 200, height - 300, textPaint);
            textPaint.setTextSize(40);
            textPaint.setColor(Color.WHITE);
        }

        invalidate();
    }

    private void drawTechnicalHUD(Canvas canvas, int w, int h) {
        float padding = 40f;
        float lineSize = 60f;
        crosshairPaint.setAlpha((int)(120 + 30 * Math.sin(glowPulse * 5)));
        
        // Horizontal/Vertical Center Lines
        canvas.drawLine(w/2f - 100, h/2f, w/2f + 100, h/2f, crosshairPaint);
        canvas.drawLine(w/2f, h/2f - 100, w/2f, h/2f + 100, crosshairPaint);
        
        // Scanner Rectangle
        canvas.drawRect(padding, padding, w - padding, h - padding, crosshairPaint);
    }

    private void drawStarMap(Canvas canvas, int width, int height) {
        // Draw Pole Star (Dhruva Tārā) as a Gold Mandala
        float poleX = calculateX(0, width);
        float poleY = height / 5f;
        drawMandala(canvas, poleX, poleY, 20);
        canvas.drawLine(poleX, poleY, poleX, height, whiteLinePaint);
        canvas.drawText("Dhruva Tārā", poleX + 30, poleY, textPaint);

        // Draw Nakshatras as Mini Mandalas
        for (int i = 0; i < 27; i++) {
            float az = (i * 13.33f + 45) % 360;
            float x = calculateX(az, width);
            if (x >= -200 && x <= width + 200) {
                float y = height / 4f + (float)(Math.sin(i + glowPulse) * 30);
                drawMandala(canvas, x, y, 10);
                canvas.drawText(NAKSHATRAS[i], x + 15, y, textPaint);
            }
        }
    }

    private void drawMandala(Canvas canvas, float x, float y, float radius) {
        starPaint.setAlpha((int)(180 + 75 * Math.sin(glowPulse * 4)));
        canvas.drawCircle(x, y, radius, starPaint);
        canvas.drawRect(x - radius, y - radius, x + radius, y + radius, starPaint);
        // Draw a rotated square for a basic geometric Mandala pattern
        canvas.save();
        canvas.rotate(45, x, y);
        canvas.drawRect(x - radius, y - radius, x + radius, y + radius, starPaint);
        canvas.restore();
    }

    private void drawDikpalakaHUD(Canvas canvas, int width, int height) {
        for (int i = 0; i < 8; i++) {
            float dirAz = i * 45;
            float x = calculateX(dirAz, width);
            if (x >= -300 && x <= width + 300) {
                iksHudPaint.setAlpha(200 + (int)(55 * Math.sin(glowPulse * 2)));
                canvas.drawText(DIK_PALAKAS[i], x, height / 3f - 80, iksHudPaint);
                canvas.drawText(VEDIC_DIRECTIONS[i], x, height / 3f, textPaint);
            }
        }
    }

    private void drawARRoutes(Canvas canvas, int width, int height) {
        // Alternates as Ink Lines
        if (altRoutes != null && cachedAltBearings != null) {
            Paint inkPaint = new Paint(linePaint);
            inkPaint.setColor(Color.parseColor("#2F4F4F"));
            inkPaint.setAlpha(220);
            inkPaint.setStrokeWidth(12);
            for (int i = 0; i < altRoutes.size(); i++) {
                drawPathOnGround(canvas, altRoutes.get(i), cachedAltBearings.get(i), inkPaint, width, height, 0.5f); 
            }
        }

        // Main Route with Sacred Glow
        if (routePoints != null && cachedMainBearings != null) {
            drawPathOnGround(canvas, routePoints, cachedMainBearings, glowPaint, width, height, animationProgress);
            drawPathOnGround(canvas, routePoints, cachedMainBearings, linePaint, width, height, animationProgress);
        }
    }

    private void drawPathOnGround(Canvas canvas, PointList points, float[] bearings, Paint p, int w, int h, float progress) {
        routePath.reset();
        boolean first = true;
        int limit = (int) (Math.min(points.size(), 30) * progress);
        if (limit < 2) return;

        for (int i = 0; i < limit; i++) {
            float bearing = bearings[i];
            float x = calculateX(bearing, w);
            float y = h * (0.85f - (i * 0.02f));
            if (first) {
                routePath.moveTo(x, y);
                first = false;
            } else {
                routePath.lineTo(x, y);
            }
        }
        canvas.drawPath(routePath, p);
    }

    private void drawSuryaSpashta(Canvas canvas, int width, int height) {
        SuryaSiddhantaCalc.SunPosition sun = SuryaSiddhantaCalc.getSunPosition(currentLat, currentLon);
        float x = calculateX((float)sun.azimuth, width);
        float y = (float)(height / 2 - Math.toRadians(sun.altitude) * height);
        
        if (x >= 0 && x <= width) {
            // Bind Sun Position to Icon/Mandala
            canvas.drawCircle(x, y, 40, saffronPaint);
            saffronPaint.setStyle(Paint.Style.STROKE);
            saffronPaint.setStrokeWidth(5);
            canvas.drawCircle(x, y, 55, saffronPaint);
            saffronPaint.setStyle(Paint.Style.FILL);
            
            // Text Label
            textPaint.setColor(Color.parseColor("#FFD700"));
            canvas.drawText("Surya (Sun)", x + 60, y, textPaint);
        }
    }

    private void drawUjjainMeridian(Canvas canvas, int width, int height) {
        float x = calculateX((float)((UJJAIN_LON > currentLon) ? 90 : 270), width); // Simplified bearing
        if (x >= 0 && x <= width) {
            canvas.drawLine(x, 0, x, height, goldLinePaint);
            textPaint.setColor(Color.parseColor("#FFD700"));
            canvas.drawText("Avanti Prime Meridian", x + 20, 100, textPaint);
            
            double yojanaOffset = SuryaSiddhantaCalc.calculateDesantara(currentLon);
            canvas.drawText(String.format(java.util.Locale.US, "Desantara: %.2f Yojanas", Math.abs(yojanaOffset)), x + 20, 160, textPaint);
            textPaint.setColor(Color.WHITE);
        }
    }

    private float calculateX(float targetAzimuth, int width) {
        float relativeAzimuth = (targetAzimuth - azimuth + 540) % 360 - 180;
        float fov = 60f;
        return (relativeAzimuth / (fov / 2f)) * (width / 2f) + (width / 2f);
    }

    private double bearing(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaLambda = Math.toRadians(lon2 - lon1);
        double y = Math.sin(deltaLambda) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(deltaLambda);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }
}
