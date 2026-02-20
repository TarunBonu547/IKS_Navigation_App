package com.example.iksnavigationapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.util.ArrayList;

/**
 * A custom view to display the IKS navigation map, including landmarks, roads, and the calculated path.
 */
public class IKSMapView extends View {

    private float offsetX = -150;
    private float offsetY = 0;

    private ArrayList<Landmark> landmarks;
    private ArrayList<ArrayList<Edge>> graph;
    private ArrayList<Integer> path;

    private Paint roadPaint;
    private Paint nodePaint;
    private Paint pathPaint;
    private Paint textPaint;

    /**
     * Constructs an IKSMapView with the given context, landmarks, graph, and path.
     */
    public IKSMapView(Context context,
                      ArrayList<Landmark> landmarks,
                      ArrayList<ArrayList<Edge>> graph,
                      ArrayList<Integer> path) {

        super(context);

        this.landmarks = landmarks;
        this.graph = graph;
        this.path = path;

        initializePaints();
    }

    /**
     * Initializes the paint objects used for drawing.
     */
    private void initializePaints() {

        roadPaint = new Paint();
        roadPaint.setColor(Color.GRAY);
        roadPaint.setStrokeWidth(6);

        pathPaint = new Paint();
        pathPaint.setColor(Color.YELLOW);
        pathPaint.setStrokeWidth(12);

        nodePaint = new Paint();
        nodePaint.setColor(Color.BLUE);

        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(35);
    }

    /**
     * Draws the map, including roads, the path, and landmarks.
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        drawRoads(canvas);
        drawPath(canvas);
        drawLandmarks(canvas);
    }

    /**
     * Draws the roads on the map.
     */
    private void drawRoads(Canvas canvas) {

        for (int i = 0; i < graph.size(); i++) {
            Landmark from = landmarks.get(i);

            for (Edge edge : graph.get(i)) {
                Landmark to = landmarks.get(edge.to);

                canvas.drawLine(
                        from.x + offsetX, from.y + offsetY,
                        to.x + offsetX, to.y + offsetY,
                        roadPaint
                );
            }
        }
    }

    /**
     * Draws the calculated path on the map.
     */
    private void drawPath(Canvas canvas) {

        if (path == null || path.size() < 2) return;

        for (int i = 0; i < path.size() - 1; i++) {
            Landmark from = landmarks.get(path.get(i));
            Landmark to = landmarks.get(path.get(i + 1));

            canvas.drawLine(
                    from.x + offsetX, from.y + offsetY,
                    to.x + offsetX, to.y + offsetY,
                    pathPaint
            );
        }
    }

    /**
     * Draws the landmarks on the map.
     */
    private void drawLandmarks(Canvas canvas) {

        for (Landmark lm : landmarks) {

            canvas.drawCircle(lm.x + offsetX, lm.y + offsetY, 20, nodePaint);

            canvas.drawText(
                    lm.name,
                    lm.x + offsetX + 25,
                    lm.y + offsetY,
                    textPaint
            );
        }
    }
}