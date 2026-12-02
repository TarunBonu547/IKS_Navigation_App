package com.example.iksnavigationapp;

import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class FeatureNavigationInstrumentedTest {

    @Rule
    public final ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void dashboardCardsShowTheirFeatureFragments() {
        activityRule.getScenario().onActivity(activity -> {
            FragmentManager fragmentManager = activity.getSupportFragmentManager();
            assertCardOpens(activity, fragmentManager, R.id.cardDashboardRoute,
                    "route_planner", RoutePlannerFragment.class);

            activity.showFeatureScreen("home");
            assertCardOpens(activity, fragmentManager, R.id.cardDashboardCompass,
                    "compass", CompassFragment.class);

            activity.showFeatureScreen("home");
            assertCardOpens(activity, fragmentManager, R.id.cardDashboardSun,
                    "sun_calibration", SunCalibrationFragment.class);

            activity.showFeatureScreen("home");
            assertCardOpens(activity, fragmentManager, R.id.cardDashboardSteps,
                    "step_counter", FeatureScreenFragment.class);
        });
    }

    private static void assertCardOpens(MainActivity activity, FragmentManager fragmentManager,
                                        int cardId, String screen,
                                        Class<? extends Fragment> expectedClass) {
        Fragment home = fragmentManager.findFragmentByTag("screen:home");
        assertNotNull(home);
        assertNotNull(home.getView());
        View card = home.getView().findViewById(cardId);
        assertNotNull(card);
        assertTrue("Dashboard card must handle clicks", card.performClick());

        Fragment destination = fragmentManager.findFragmentByTag("screen:" + screen);
        assertNotNull(destination);
        assertTrue(expectedClass.isInstance(destination));
        assertTrue("Selected feature fragment must be visible", destination.isVisible());
        assertNotNull(destination.getView());
    }
}
