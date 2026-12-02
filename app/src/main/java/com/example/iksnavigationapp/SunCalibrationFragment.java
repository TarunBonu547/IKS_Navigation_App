package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.LinearProgressIndicator;

public class SunCalibrationFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sun_calibration, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        view.findViewById(R.id.btnSunLock).setOnClickListener(v -> host.startSunLockFromScreen());
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        ((MainActivity) requireActivity()).startCompassMonitoring();
        refresh();
    }

    @Override
    public void onPause() {
        ((MainActivity) requireActivity()).stopCompassMonitoring();
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        MainActivity host = (MainActivity) requireActivity();
        if (hidden) host.stopCompassMonitoring();
        else {
            host.startCompassMonitoring();
            refresh();
        }
    }

    void refresh() {
        if (!isAdded() || getView() == null) return;
        MainActivity host = (MainActivity) requireActivity();
        ((TextView) getView().findViewById(R.id.tvSunAzimuth)).setText(host.getSolarAzimuthLabel());
        ((TextView) getView().findViewById(R.id.tvSunAltitude)).setText(host.getSolarAltitudeLabel());
        ((TextView) getView().findViewById(R.id.tvSunTime)).setText(host.getLocalTimeLabel());
        ((TextView) getView().findViewById(R.id.tvSunCoordinates)).setText(host.getSolarCoordinatesLabel());
        ((TextView) getView().findViewById(R.id.tvSunRawHeading)).setText(host.getRawHeadingLabel());
        ((TextView) getView().findViewById(R.id.tvSunOffset)).setText(host.getCalibrationOffsetLabel());
        ((TextView) getView().findViewById(R.id.tvSunValidity)).setText(host.getCalibrationValidityLabel());
        ((TextView) getView().findViewById(R.id.tvSunResult)).setText(host.getCalibrationResultLabel());
        ((TextView) getView().findViewById(R.id.tvSunSamples))
                .setText(getString(R.string.sun_sample_progress, host.getCalibrationSampleCount()));
        LinearProgressIndicator progress = getView().findViewById(R.id.progressSunCalibration);
        progress.setProgressCompat(Math.min(20, host.getCalibrationSampleCount()), true);
    }
}
