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

    private Paint dialPaint;
    private Paint udayaPaint;

    private Paint needlePaint;
    private Paint northNeedlePaint;
    private boolean isSolarLocked = false;
    private float solarLockProgress = 0f;
    private String currentLagna = "";
    private float trueNorthOffset = 0f;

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

        glowPaint = new Paint(linePaint);
        glowPaint.setColor(Color.parseColor("#FF9933")); // Saffron Glow
        glowPaint.setStrokeWidth(32);
        glowPaint.setAlpha(120);
        glowPaint.setMaskFilter(new android.graphics.BlurMaskFilter(15, android.graphics.BlurMaskFilter.Blur.NORMAL));

        iksHudPaint = new Paint();
        iksHudPaint.setColor(Color.parseColor("#FF9933")); // Neon Saffron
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
        saffronPaint.setColor(Color.parseColor("#FF9933")); // Neon Saffron
        saffronPaint.setStyle(Paint.Style.FILL);
        saffronPaint.setAntiAlias(true);

        goldLinePaint = new Paint();
        goldLinePaint.setColor(Color.parseColor("#FFD700"));
        goldLinePaint.setStrokeWidth(8);
        goldLinePaint.setAntiAlias(true);

        dialPaint = new Paint();
        dialPaint.setColor(Color.parseColor("#4DFFD700")); // Semi-transparent Gold
        dialPaint.setStyle(Paint.Style.STROKE);
        dialPaint.setStrokeWidth(4);
        dialPaint.setAntiAlias(true);

        udayaPaint = new Paint();
        udayaPaint.setColor(Color.parseColor("#FF4500")); // Orange Red for Sunrise/East
        udayaPaint.setTextSize(50);
        udayaPaint.setAntiAlias(true);
        udayaPaint.setFakeBoldText(true);
        udayaPaint.setTypeface(android.graphics.Typeface.SERIF);

        needlePaint = new Paint();
        needlePaint.setColor(Color.WHITE);
        needlePaint.setStrokeWidth(24);
        needlePaint.setAntiAlias(true);
        needlePaint.setStyle(Paint.Style.FILL_AND_STROKE);
        needlePaint.setStrokeCap(Paint.Cap.ROUND);

        northNeedlePaint = new Paint(needlePaint);
        northNeedlePaint.setColor(Color.parseColor("#FF9933")); // Saffron for North
        northNeedlePaint.setStrokeWidth(32);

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

    public void updatePosition(double lat, double lon) {
        this.currentLat = lat;
        this.currentLon = lon;
        
        // Refresh bearings for ground-matching AR markers
        if (routePoints != null && cachedMainBearings != null) {
            for (int i = 0; i < routePoints.size(); i++) {
                cachedMainBearings[i] = (float) bearing(lat, lon, routePoints.getLat(i), routePoints.getLon(i));
            }
        }
        
        if (altRoutes != null && cachedAltBearings != null) {
            for (int j = 0; j < altRoutes.size(); j++) {
                PointList alt = altRoutes.get(j);
                float[] b = cachedAltBearings.get(j);
                if (b != null && b.length == alt.size()) {
                    for (int i = 0; i < alt.size(); i++) {
                        b[i] = (float) bearing(lat, lon, alt.getLat(i), alt.getLon(i));
                    }
                }
            }
        }
        invalidate();
    }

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

        // New: Siddhantic AR Overlay Components
        drawSiddhanticOverlay(canvas, width, height);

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

    private void drawSiddhanticOverlay(Canvas canvas, int width, int height) {
        float centerX = width / 2f;
        float centerY = height / 2f;
        float radius = Math.min(width, height) * 0.35f;

        // Draw Rotating Circular Dial
        canvas.save();
        // The dial rotates counter-clockwise as the phone rotates clockwise
        canvas.rotate(-azimuth, centerX, centerY);
        
        // Main Circle
        canvas.drawCircle(centerX, centerY, radius, dialPaint);
        canvas.drawCircle(centerX, centerY, radius + 10, dialPaint);

        // Degree markers and Vedic labels
        for (int i = 0; i < 360; i += 15) {
            float angle = (float) Math.toRadians(i);
            float startX = centerX + (float) Math.cos(angle) * radius;
            float startY = centerY + (float) Math.sin(angle) * radius;
            float stopX = centerX + (float) Math.cos(angle) * (radius - 20);
            float stopY = centerY + (float) Math.sin(angle) * (radius - 20);
            canvas.drawLine(startX, startY, stopX, stopY, dialPaint);
            
            if (i % 45 == 0) {
                String label = VEDIC_DIRECTIONS[i / 45];
                float textX = centerX + (float) Math.cos(angle) * (radius - 60);
                float textY = centerY + (float) Math.sin(angle) * (radius - 60);
                canvas.drawText(label.substring(0, 1), textX - 10, textY + 10, textPaint);
            }
        }
        canvas.restore();

        // Mark True East (Udaya) on the camera feed
        float eastX = calculateX(90, width); // East is 90 degrees
        if (eastX >= 0 && eastX <= width) {
            canvas.drawLine(eastX, centerY - 100, eastX, centerY + 100, udayaPaint);
            canvas.drawText("UDAYA (EAST)", eastX + 20, centerY, udayaPaint);
        }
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
        float sunX = calculateX((float)sun.azimuth, width);
        float sunY = (float)(height / 2 - Math.toRadians(sun.altitude) * height);
        
        float screenCenterX = width / 2f;
        float screenCenterY = height / 2f;

        // Check for Solar Lock (Within 5 degrees)
        double dist = Math.sqrt(Math.pow(sunX - screenCenterX, 2) + Math.pow(sunY - screenCenterY, 2));
        if (dist < 150) {
            solarLockProgress += 0.02f;
            if (solarLockProgress >= 1.0f) {
                solarLockProgress = 1.0f;
                if (!isSolarLocked) {
                    isSolarLocked = true;
                    currentLagna = SuryaSiddhantaCalc.getLagna(currentLat, currentLon);
                    trueNorthOffset = azimuth; // Simplified lock
                }
            }
        } else {
            solarLockProgress = Math.max(0, solarLockProgress - 0.01f);
        }

        if (sunX >= 0 && sunX <= width) {
            // Bind Sun Position to Icon/Mandala
            canvas.drawCircle(sunX, sunY, 40, saffronPaint);
            saffronPaint.setStyle(Paint.Style.STROKE);
            saffronPaint.setStrokeWidth(5);
            canvas.drawCircle(sunX, sunY, 55 + (10 * (float)Math.sin(System.currentTimeMillis()/200.0)), saffronPaint);
            saffronPaint.setStyle(Paint.Style.FILL);
            
            // Text Label
            textPaint.setColor(Color.parseColor("#FFD700"));
            canvas.drawText("Surya (Sun)", sunX + 60, sunY, textPaint);

            if (solarLockProgress > 0) {
                Paint lockPaint = new Paint(saffronPaint);
                lockPaint.setStyle(Paint.Style.STROKE);
                lockPaint.setStrokeWidth(10);
                canvas.drawArc(sunX - 80, sunY - 80, sunX + 80, sunY + 80, -90, 360 * solarLockProgress, false, lockPaint);
                
                if (solarLockProgress < 1.0f) {
                    textPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("LOCKING SOLAR ANCHOR", screenCenterX, screenCenterY + 200, textPaint);
                    textPaint.setTextAlign(Paint.Align.LEFT);
                }
            }
        }

        if (isSolarLocked) {
            draw3DCompass(canvas, width, height);
            drawCalibrationCard(canvas, width, height);
        }
    }

    private void draw3DCompass(Canvas canvas, int width, int height) {
        float centerX = width / 2f;
        float centerY = height * 0.8f; // "Floor" of the camera view
        float radius = 300f;

        canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(-azimuth); // Align with real world North

        // Draw Base Circle
        canvas.drawCircle(0, 0, radius, dialPaint);

        // Draw Needles
        drawNeedle(canvas, 0, radius * 1.2f, "Uttara (N)", northNeedlePaint);   // North
        drawNeedle(canvas, 90, radius, "Purva (E)", needlePaint);   // East
        drawNeedle(canvas, 180, radius, "Dakshina (S)", needlePaint); // South
        drawNeedle(canvas, 270, radius, "Paschima (W)", needlePaint); // West

        canvas.restore();
    }

    private void drawNeedle(Canvas canvas, float angle, float length, String label, Paint paint) {
        canvas.save();
        canvas.rotate(angle);
        
        Path needlePath = new Path();
        needlePath.moveTo(0, -length);
        needlePath.lineTo(40, 0);
        needlePath.lineTo(-40, 0);
        needlePath.close();
        
        canvas.drawPath(needlePath, paint);
        
        // Glow effect
        Paint compassGlow = new Paint(glowPaint);
        compassGlow.setStrokeWidth(48);
        compassGlow.setAlpha(200);
        canvas.drawPath(needlePath, compassGlow);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(label, 0, -length - 20, textPaint);
        canvas.restore();
    }

    private void drawCalibrationCard(Canvas canvas, int width, int height) {
        float cardWidth = 700f;
        float cardHeight = 250f;
        float left = (width - cardWidth) / 2f;
        float top = height - cardHeight - 100f;

        Paint cardBg = new Paint();
        cardBg.setColor(Color.parseColor("#CC000000")); // Glass-morphic dark
        canvas.drawRoundRect(left, top, left + cardWidth, top + cardHeight, 30, 30, cardBg);

        textPaint.setColor(Color.parseColor("#2ECC71")); // Success Green
        textPaint.setTextSize(50);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Solar Calibration Complete", width / 2f, top + 70, textPaint);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(40);
        canvas.drawText("True North Offset: " + String.format(java.util.Locale.US, "%.2f", trueNorthOffset) + "°", width / 2f, top + 140, textPaint);
        canvas.drawText("Lagna: " + currentLagna, width / 2f, top + 200, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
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
