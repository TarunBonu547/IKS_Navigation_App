package com.example.iksnavigationapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.util.ArrayList;

/**
 * IKSMapView is a custom View that renders the navigation map on the screen.
 * It draws landmarks as nodes, roads as lines, and highlights the calculated path.
 */
public class IKSMapView extends View {

    private float offsetX = -150;
    private float offsetY = 0;

    private ArrayList<Landmark> landmarks;
    private ArrayList<ArrayList<Edge>> graph;
    private ArrayList<Integer> path;
    private ArrayList<String> blockedEdges;

    private Paint roadPaint;
    private Paint nodePaint;
    private Paint pathPaint;
    private Paint textPaint;
    private Paint distancePaint;

    /**
     * Initializes the IKSMapView with the required data for rendering the navigation environment.
     * It stores landmarks, the graph structure, the current path, and any blocked roads.
     */
    public IKSMapView(Context context,
                      ArrayList<Landmark> landmarks,
                      ArrayList<ArrayList<Edge>> graph,
                      ArrayList<Integer> path,
                      ArrayList<String> blockedEdges) {

        super(context);

        this.landmarks = landmarks;
        this.graph = graph;
        this.path = path;
        this.blockedEdges = blockedEdges;

        initializePaints();
    }

    /**
     * Configures the Paint objects used to draw different map elements like roads, paths, and text.
     * Each paint is customized with specific colors and stroke widths for visual clarity.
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

        distancePaint = new Paint();
        distancePaint.setColor(Color.BLACK);
        distancePaint.setTextSize(28);
        distancePaint.setTextAlign(Paint.Align.CENTER);
    }

    /**
     * The primary drawing method that renders the entire map onto the provided Canvas.
     * It sequentially draws roads, the active path, and landmarks on top.
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        drawRoads(canvas);
        drawPath(canvas);
        drawLandmarks(canvas);
    }

    /**
     * Checks if the road between two specific landmarks is currently marked as blocked.
     * It returns true if the edge exists in the blockedEdges list, regardless of direction.
     */
    private boolean isEdgeBlocked(int u, int v) {

        String edge1 = u + "-" + v;
        String edge2 = v + "-" + u;

        return blockedEdges != null &&
                (blockedEdges.contains(edge1) || blockedEdges.contains(edge2));
    }

    /**
     * Renders all the road connections between landmarks defined in the graph.
     * It uses red for blocked roads and gray for open ones, including distance labels.
     */
    private void drawRoads(Canvas canvas) {

        for (int i = 0; i < graph.size(); i++) {

            Landmark from = landmarks.get(i);

            for (Edge edge : graph.get(i)) {

                if (i < edge.to) {

                    Landmark to = landmarks.get(edge.to);

                    float startX = from.x + offsetX;
                    float startY = from.y + offsetY;
                    float endX = to.x + offsetX;
                    float endY = to.y + offsetY;

                    if (isEdgeBlocked(i, edge.to)) {
                        roadPaint.setColor(Color.RED);
                    } else {
                        roadPaint.setColor(Color.GRAY);
                    }

                    canvas.drawLine(startX, startY, endX, endY, roadPaint);

                    float midX = (startX + endX) / 2;
                    float midY = (startY + endY) / 2;

                    float dx = endX - startX;
                    float dy = endY - startY;

                    float length = (float) Math.sqrt(dx * dx + dy * dy);

                    if (length != 0) {

                        float perpX = -dy / length;
                        float perpY = dx / length;

                        float textX = midX + perpX * 80;
                        float textY = midY + perpY * 30;

                        canvas.drawText(
                                String.format("%.1f km", edge.distance),
                                textX,
                                textY,
                                distancePaint
                        );
                    }

                }
            }
        }
    }

    /**
     * Draws the calculated optimal path as a thick, highlighted line on the map.
     * It iterates through the path indices and connects the corresponding landmarks.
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
     * Draws small circles and text labels for each landmark defined in the landmarks list.
     * It ensures each point of interest is visually represented and named on the map.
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