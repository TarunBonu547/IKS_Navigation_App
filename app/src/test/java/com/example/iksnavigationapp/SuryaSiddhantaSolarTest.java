package com.example.iksnavigationapp;

import org.junit.Test;

import static org.junit.Assert.*;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * JVM unit tests for SuryaSiddhantaSolar (pure Java, no Android dependencies).
 */
public class SuryaSiddhantaSolarTest {

    @Test
    public void hyderabadSunPositionAt20261201T0300Z() {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.set(2026, Calendar.DECEMBER, 1, 3, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long utcMillis = cal.getTimeInMillis();

        SuryaSiddhantaSolar.Result sun = SuryaSiddhantaSolar.compute(utcMillis, 17.385, 78.4867);

        assertEquals("sun azimuth at Hyderabad 2026-12-01T03:00:00Z", 125.2, sun.azimuthDeg, 0.3);
        assertEquals("sun altitude at Hyderabad 2026-12-01T03:00:00Z", 24.3, sun.altitudeDeg, 0.3);
    }
}
