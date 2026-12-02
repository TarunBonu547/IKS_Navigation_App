package com.example.iksnavigationapp;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.graphhopper.GHResponse;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RoutingManagerInstrumentedTest {

    @Test
    public void routeConnectsKnownHyderabadRoadPoints() throws InterruptedException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        RoutingManager manager = new RoutingManager(context);
        CountDownLatch initialized = new CountDownLatch(1);
        AtomicReference<String> failure = new AtomicReference<>();

        manager.initializeOfflineEngine(null, initialized::countDown,
                () -> {
                    failure.set("Offline routing engine failed to initialize");
                    initialized.countDown();
                });

        assertTrue("Offline routing engine initialization timed out",
                initialized.await(10, TimeUnit.MINUTES));
        assertTrue(failure.get(), failure.get() == null);

        try {
            GHResponse response = manager.calculateAuspiciousRoute(
                    17.450606, 78.381907, 17.453180, 78.378891);
            assertNotNull("GraphHopper returned no route response", response);
            assertFalse("GraphHopper route errors: " + response.getErrors(), response.hasErrors());
            assertTrue("Route geometry should include multiple points",
                    response.getBest().getPoints().size() > 1);
        } finally {
            manager.close();
        }
    }
}
