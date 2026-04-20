package com.example.iksnavigationapp;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.mapsforge.core.model.LatLong;

import java.util.ArrayList;
import java.util.List;

/**
 * NavSurface represents the walkable geographic surface using JTS Polygons.
 * It replaces the node/edge graph with a continuous area-based model.
 */
public class NavSurface {
    private final List<Polygon> walkableAreas;
    private final GeometryFactory geometryFactory;

    public NavSurface() {
        this.walkableAreas = new ArrayList<>();
        this.geometryFactory = new GeometryFactory();
    }

    /**
     * Adds a walkable polygon (e.g., a road, park, or path) to the surface.
     */
    public void addWalkableArea(Polygon area) {
        if (area != null) {
            walkableAreas.add(area);
        }
    }

    /**
     * Checks if a geographic point lies within any of the defined walkable areas.
     */
    public boolean isInsideWalkableArea(LatLong point) {
        Coordinate coord = new Coordinate(point.longitude, point.latitude);
        Point jtsPoint = geometryFactory.createPoint(coord);

        for (Polygon area : walkableAreas) {
            if (area.contains(jtsPoint)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Clears all walkable areas from the surface.
     */
    public void clear() {
        walkableAreas.clear();
    }

    public List<Polygon> getWalkableAreas() {
        return new ArrayList<>(walkableAreas);
    }
}
