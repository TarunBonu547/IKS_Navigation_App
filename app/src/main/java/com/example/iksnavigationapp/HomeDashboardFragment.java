package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class HomeDashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        view.findViewById(R.id.btnDashboardOpenMap).setOnClickListener(v -> host.showMapScreen());
        view.findViewById(R.id.cardDashboardRoute).setOnClickListener(v -> host.showFeatureScreen("route_planner"));
        view.findViewById(R.id.cardDashboardCompass).setOnClickListener(v -> host.showFeatureScreen("compass"));
        view.findViewById(R.id.cardDashboardSun).setOnClickListener(v -> host.showFeatureScreen("sun_calibration"));
        view.findViewById(R.id.cardDashboardSteps).setOnClickListener(v -> host.showFeatureScreen("step_counter"));
        view.findViewById(R.id.cardDashboardTools).setOnClickListener(v -> host.showFeatureScreen("siddhanta_tools"));
        view.findViewById(R.id.cardDashboardData).setOnClickListener(v -> host.showFeatureScreen("experimental_data"));
        view.findViewById(R.id.cardDashboardSettings).setOnClickListener(v -> host.showFeatureScreen("settings"));
        view.findViewById(R.id.cardDashboardAbout).setOnClickListener(v -> host.showFeatureScreen("about"));
        refreshStatus();
    }

    void refreshStatus() {
        if (!isAdded() || getView() == null) return;
        MainActivity host = (MainActivity) requireActivity();
        TextView heading = getView().findViewById(R.id.dashboardHeading);
        TextView headingStatus = getView().findViewById(R.id.dashboardHeadingStatus);
        if (host.hasHeadingReading()) {
            heading.setText(host.getLiveHeadingLabel());
            headingStatus.setText(host.getHeadingModeLabel());
        } else {
            heading.setText(R.string.live_heading_unavailable);
            headingStatus.setText(R.string.dashboard_heading_waiting);
        }
        setStatus(R.id.statusMap, host.isOfflineMapAvailable()
                ? R.string.status_map_ready : R.string.status_map_missing);
        setStatus(R.id.statusRouting, host.isRoutingEngineReady()
                ? R.string.status_routing_ready : R.string.status_routing_loading);
        setStatus(R.id.statusSensor, host.isCompassSensorAvailable()
                ? R.string.status_sensor_ready : R.string.status_sensor_missing);
        setStatus(R.id.statusCalibration, host.isSunCalibrationValid()
                ? R.string.status_calibration_valid : R.string.status_calibration_empty);
        setStatus(R.id.statusLocation, host.hasLocationPermission()
                ? R.string.status_location_granted : R.string.status_location_needed);
    }

    private void setStatus(int viewId, int textId) {
        TextView status = getView().findViewById(viewId);
        status.setText(textId);
    }
}
