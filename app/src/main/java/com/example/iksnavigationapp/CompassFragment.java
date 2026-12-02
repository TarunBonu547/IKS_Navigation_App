package com.example.iksnavigationapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class CompassFragment extends Fragment {
    private final Handler headingRefreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable headingRefresh = new Runnable() {
        @Override
        public void run() {
            refreshHeading();
            headingRefreshHandler.postDelayed(this, 1000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_compass, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        MaterialButtonToggleGroup group = view.findViewById(R.id.groupHeadingMode);
        group.check(buttonForMode(host.getHeadingMode()));
        group.addOnButtonCheckedListener((toggleGroup, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnHeadingRaw) {
                host.setHeadingMode(MainActivity.HeadingMode.RAW);
            } else if (checkedId == R.id.btnHeadingFixed) {
                host.setHeadingMode(MainActivity.HeadingMode.FIXED_185);
            } else if (checkedId == R.id.btnHeadingSun) {
                host.setHeadingMode(MainActivity.HeadingMode.SUN_CALIBRATED);
            }
            refreshHeading();
        });
        view.findViewById(R.id.btnCompassSunCalibration)
                .setOnClickListener(v -> host.showFeatureScreen("sun_calibration"));
        view.findViewById(R.id.btnRecordHeadingTest)
                .setOnClickListener(v -> host.recordHeadingTestFromScreen());
        refreshHeading();
    }

    @Override
    public void onResume() {
        super.onResume();
        ((MainActivity) requireActivity()).startCompassMonitoring();
        refreshHeading();
        startHeadingRefresh();
    }

    @Override
    public void onPause() {
        headingRefreshHandler.removeCallbacks(headingRefresh);
        ((MainActivity) requireActivity()).stopCompassMonitoring();
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        MainActivity host = (MainActivity) requireActivity();
        if (hidden) {
            headingRefreshHandler.removeCallbacks(headingRefresh);
            host.stopCompassMonitoring();
        }
        else {
            host.startCompassMonitoring();
            refreshHeading();
            startHeadingRefresh();
        }
    }

    void refreshHeading() {
        if (!isAdded() || getView() == null) return;
        MainActivity host = (MainActivity) requireActivity();
        boolean available = host.hasHeadingReading();
        ((CompassDialView) getView().findViewById(R.id.compassDial))
                .setHeading(host.getCurrentHeading(), available);
        ((TextView) getView().findViewById(R.id.tvCompassHeading))
                .setText(host.getLiveHeadingLabel());
        ((TextView) getView().findViewById(R.id.tvCompassRawHeading))
                .setText(host.getRawHeadingLabel());
        TextView headingMethods = getView().findViewById(R.id.tvCompassHeadingMethods);
        headingMethods.setText(host.getHeadingTestSummary());
        headingMethods.setTextColor(ContextCompat.getColor(requireContext(),
                host.isHeadingLockExpired() ? R.color.status_warning : R.color.text_secondary));
        ((TextView) getView().findViewById(R.id.tvCompassDirection))
                .setText(host.getHeadingModeLabel());
        ((TextView) getView().findViewById(R.id.tvCompassSensorStatus))
                .setText(host.isCompassSensorAvailable()
                        ? R.string.compass_sensor_ready : R.string.compass_sensor_missing);
        ((MaterialButtonToggleGroup) getView().findViewById(R.id.groupHeadingMode))
                .check(buttonForMode(host.getHeadingMode()));
    }

    private void startHeadingRefresh() {
        headingRefreshHandler.removeCallbacks(headingRefresh);
        headingRefreshHandler.post(headingRefresh);
    }

    private int buttonForMode(MainActivity.HeadingMode mode) {
        if (mode == MainActivity.HeadingMode.FIXED_185) return R.id.btnHeadingFixed;
        if (mode == MainActivity.HeadingMode.SUN_CALIBRATED) return R.id.btnHeadingSun;
        return R.id.btnHeadingRaw;
    }
}
