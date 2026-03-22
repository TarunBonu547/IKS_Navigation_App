package com.example.iksnavigationapp;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * ExampleInstrumentedTest is an instrumented test class that runs on an Android device.
 * It is used to verify that the application context is correctly set up.
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {
    /**
     * Verifies that the package name of the app context matches the expected package name.
     */
    @Test
    public void useAppContext() {
        // Context of the app under test.
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.example.iksnavigationapp", appContext.getPackageName());
    }
}