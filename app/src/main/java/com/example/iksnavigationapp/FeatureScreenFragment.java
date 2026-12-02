package com.example.iksnavigationapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class FeatureScreenFragment extends Fragment {
    private static final String ARG_SCREEN = "screen";
    private String screen = "";
    private TextView status;
    private TextView detail;
    private ActivityResultLauncher<Intent> exportLauncher;
    private String pendingExportFile;

    static FeatureScreenFragment newInstance(String screen) {
        FeatureScreenFragment fragment = new FeatureScreenFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SCREEN, screen);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() != android.app.Activity.RESULT_OK
                            || result.getData() == null || result.getData().getData() == null) {
                        return;
                    }
                    copyCsvToUri(result.getData().getData());
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_feature_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        screen = getArguments() == null ? "" : getArguments().getString(ARG_SCREEN, "");
        TextView title = view.findViewById(R.id.featureTitle);
        TextView description = view.findViewById(R.id.featureDescription);
        status = view.findViewById(R.id.featureStatus);
        detail = view.findViewById(R.id.featureStatusDetail);
        LinearLayout content = view.findViewById(R.id.featureContent);
        View defaultAction = view.findViewById(R.id.btnFeatureAction);

        switch (screen) {
            case "route_planner":
                title.setText(R.string.feature_route_title);
                description.setText(R.string.feature_route_description);
                status.setText(host.isRoutingEngineReady()
                        ? R.string.status_routing_ready : R.string.status_routing_loading);
                detail.setText(R.string.feature_unavailable);
                break;
            case "navigation":
                title.setText(R.string.feature_navigation_title);
                description.setText(R.string.feature_navigation_description);
                status.setText(R.string.feature_screen_status);
                detail.setText(R.string.feature_unavailable);
                break;
            case "compass":
                title.setText(R.string.feature_compass_title);
                description.setText(R.string.feature_compass_description);
                status.setText(host.isCompassSensorAvailable()
                        ? R.string.status_sensor_ready : R.string.status_sensor_missing);
                detail.setText(R.string.dashboard_heading_waiting);
                break;
            case "sun_calibration":
                title.setText(R.string.feature_sun_title);
                description.setText(R.string.feature_sun_description);
                status.setText(host.isSunCalibrationValid()
                        ? R.string.status_calibration_valid : R.string.status_calibration_empty);
                detail.setText(R.string.feature_unavailable);
                break;
            case "step_counter":
                title.setText(R.string.feature_steps_title);
                description.setText(R.string.feature_steps_description);
                status.setText(host.hasStepDetector()
                        ? R.string.status_sensor_ready : R.string.status_sensor_missing);
                detail.setText(host.getStepCounterSummary());
                defaultAction.setVisibility(View.GONE);
                addAction(content, host.isStepMonitoring() ? R.string.step_stop : R.string.step_start,
                        () -> {
                            host.toggleStepMonitoring();
                            refresh();
                        });
                addAction(content, R.string.step_record_distance, host::recordDistanceTrialFromScreen);
                break;
            case "siddhanta_tools":
                title.setText(R.string.feature_tools_title);
                description.setText(R.string.feature_tools_description);
                status.setText(R.string.dashboard_system_status);
                detail.setText(host.getSiddhantaToolsSummary());
                defaultAction.setVisibility(View.GONE);
                addAction(content, R.string.feature_open_sun,
                        () -> host.showFeatureScreen("sun_calibration"));
                addAction(content, R.string.feature_open_compass,
                        () -> host.showFeatureScreen("compass"));
                break;
            case "experimental_data":
                title.setText(R.string.feature_data_title);
                description.setText(R.string.feature_data_description);
                status.setText(R.string.dashboard_data);
                detail.setText(host.getCsvStatusSummary());
                defaultAction.setVisibility(View.GONE);
                addAction(content, R.string.data_export_heading, () -> exportCsv("heading_test.csv"));
                addAction(content, R.string.data_export_distance, () -> exportCsv("distance_test.csv"));
                addAction(content, R.string.data_export_setup, () -> exportCsv("setup_test.csv"));
                break;
            case "settings":
                title.setText(R.string.feature_settings_title);
                description.setText(R.string.feature_settings_description);
                status.setText(R.string.dashboard_system_status);
                detail.setText(getUnitStatus(host));
                defaultAction.setVisibility(View.GONE);
                addAction(content, R.string.settings_metric, () -> host.setMetricUnits(true));
                addAction(content, R.string.settings_imperial, () -> host.setMetricUnits(false));
                addAction(content, R.string.settings_compass, () -> host.showFeatureScreen("compass"));
                break;
            default:
                title.setText(R.string.feature_about_title);
                description.setText(R.string.feature_about_description);
                status.setText(R.string.app_name);
                detail.setText(host.getDeviceAndVersionSummary());
                defaultAction.setVisibility(View.GONE);
                break;
        }

        view.findViewById(R.id.btnFeatureBack).setOnClickListener(v -> host.showFeatureScreen("home"));
        defaultAction.setOnClickListener(v -> host.showMapScreen());
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onPause() {
        stopStepCounterIfNeeded();
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) stopStepCounterIfNeeded();
        else refresh();
    }

    void refresh() {
        if (!isAdded() || getView() == null || detail == null) return;
        MainActivity host = (MainActivity) requireActivity();
        if ("step_counter".equals(screen)) {
            detail.setText(host.getStepCounterSummary());
            status.setText(host.hasStepDetector()
                    ? R.string.status_sensor_ready : R.string.status_sensor_missing);
            LinearLayout content = getView().findViewById(R.id.featureContent);
            if (content.getChildCount() > 0 && content.getChildAt(0) instanceof MaterialButton) {
                ((MaterialButton) content.getChildAt(0)).setText(host.isStepMonitoring()
                        ? R.string.step_stop : R.string.step_start);
            }
        } else if ("experimental_data".equals(screen)) {
            detail.setText(host.getCsvStatusSummary());
        } else if ("settings".equals(screen)) {
            detail.setText(getUnitStatus(host));
        } else if ("siddhanta_tools".equals(screen)) {
            detail.setText(host.getSiddhantaToolsSummary());
        }
    }

    private void stopStepCounterIfNeeded() {
        if (!"step_counter".equals(screen) || !isAdded()) return;
        ((MainActivity) requireActivity()).stopStepMonitoringFromScreen();
    }

    private String getUnitStatus(MainActivity host) {
        return getString(host.isMetricUnits()
                ? R.string.settings_units_metric : R.string.settings_units_imperial)
                + "\n" + host.getDeviceAndVersionSummary();
    }

    private void addAction(LinearLayout container, int label, Runnable action) {
        MaterialButton button = new MaterialButton(requireContext());
        button.setText(label);
        button.setTextColor(ContextCompat.getColor(requireContext(), R.color.app_bg));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.accent_gold)));
        button.setCornerRadius(dp(14));
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        params.topMargin = dp(8);
        container.addView(button, params);
    }

    private void exportCsv(String fileName) {
        MainActivity host = (MainActivity) requireActivity();
        File source = host.getCsvFile(fileName);
        if (source == null || !source.isFile() || source.length() == 0) {
            Toast.makeText(requireContext(), R.string.data_export_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingExportFile = fileName;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        exportLauncher.launch(intent);
    }

    private void copyCsvToUri(Uri destination) {
        MainActivity host = (MainActivity) requireActivity();
        File source = pendingExportFile == null ? null : host.getCsvFile(pendingExportFile);
        if (source == null || !source.isFile()) {
            Toast.makeText(requireContext(), R.string.data_export_failed, Toast.LENGTH_LONG).show();
            return;
        }
        try (FileInputStream input = new FileInputStream(source);
             OutputStream output = requireContext().getContentResolver().openOutputStream(destination)) {
            if (output == null) throw new IOException("Unable to open destination");
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            Toast.makeText(requireContext(), R.string.data_export_success, Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            android.util.Log.e("Siddhantanav", "CSV export failed", e);
            Toast.makeText(requireContext(), R.string.data_export_failed, Toast.LENGTH_LONG).show();
        } finally {
            pendingExportFile = null;
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
