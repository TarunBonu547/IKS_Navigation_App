package com.example.iksnavigationapp;

import android.Manifest;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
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
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class FeatureScreenFragment extends Fragment {
    private static final String ARG_SCREEN = "screen";
    private String screen = "";
    private TextView status;
    private TextView detail;
    private ActivityResultLauncher<String> exportPermissionLauncher;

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
        exportPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) copyAllCsvsToDownloads();
                    else Toast.makeText(requireContext(), R.string.data_export_failed,
                            Toast.LENGTH_LONG).show();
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
                addAction(content, getStepActionLabel(host),
                        () -> {
                            host.toggleStepMonitoring();
                            refresh();
                        });
                addAction(content, R.string.step_calibrate_stride, host::startStrideCalibrationFromScreen);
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
                addAction(content, R.string.clock_test_button, host::recordClockTestFromScreen);
                addAction(content, R.string.data_export_logs, this::exportLogs);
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
                ((MaterialButton) content.getChildAt(0)).setText(getStepActionLabel(host));
            }
            if (content.getChildCount() > 1 && content.getChildAt(1) instanceof MaterialButton) {
                content.getChildAt(1).setEnabled(!host.isStepMonitoring());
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

    private int getStepActionLabel(MainActivity host) {
        if (!host.isStepMonitoring()) return R.string.step_start;
        return host.isCalibratingStride() ? R.string.step_stop_stride : R.string.step_stop;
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

    private void exportLogs() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        copyAllCsvsToDownloads();
    }

    private void copyAllCsvsToDownloads() {
        MainActivity host = (MainActivity) requireActivity();
        File[] csvFiles = host.getCsvFiles();
        if (csvFiles == null) {
            showExportFailure(new IOException("CSV directory is unavailable"));
            return;
        }
        if (csvFiles.length == 0) {
            Toast.makeText(requireContext(), R.string.data_export_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                for (File source : csvFiles) copyCsvToMediaStore(source);
            } else {
                copyCsvsToLegacyDownloads(csvFiles);
            }
            android.util.Log.i("IKS_NAV", "Exported " + csvFiles.length
                    + " CSV files to /sdcard/Download/iks_logs/");
            Toast.makeText(requireContext(),
                    getString(R.string.data_export_success_path, csvFiles.length),
                    Toast.LENGTH_LONG).show();
        } catch (IOException | SecurityException e) {
            showExportFailure(e);
        }
    }

    private void copyCsvToMediaStore(File source) throws IOException {
        String relativePath = Environment.DIRECTORY_DOWNLOADS + "/iks_logs/";
        Uri collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        Uri destination = findExistingDownload(collection, source.getName(), relativePath);
        boolean created = destination == null;
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, source.getName());
        values.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        if (created) {
            destination = requireContext().getContentResolver().insert(collection, values);
            if (destination == null) throw new IOException("Could not create exported CSV");
        } else if (requireContext().getContentResolver().update(destination, values, null, null) <= 0) {
            throw new IOException("Could not prepare existing exported CSV");
        }

        try (FileInputStream input = new FileInputStream(source);
             OutputStream output = requireContext().getContentResolver()
                     .openOutputStream(destination, "wt")) {
            if (output == null) throw new IOException("Could not open exported CSV");
            copy(input, output);
        } catch (IOException | SecurityException e) {
            if (created) {
                requireContext().getContentResolver().delete(destination, null, null);
            } else {
                ContentValues published = new ContentValues();
                published.put(MediaStore.MediaColumns.IS_PENDING, 0);
                requireContext().getContentResolver().update(destination, published, null, null);
            }
            throw e;
        }

        ContentValues published = new ContentValues();
        published.put(MediaStore.MediaColumns.IS_PENDING, 0);
        if (requireContext().getContentResolver().update(destination, published, null, null) <= 0) {
            if (created) requireContext().getContentResolver().delete(destination, null, null);
            throw new IOException("Could not publish exported CSV");
        }
    }

    private Uri findExistingDownload(Uri collection, String fileName, String relativePath)
            throws IOException {
        String selection = MediaStore.MediaColumns.DISPLAY_NAME + "=? AND "
                + MediaStore.MediaColumns.RELATIVE_PATH + "=?";
        try (Cursor cursor = requireContext().getContentResolver().query(collection,
                new String[]{MediaStore.MediaColumns._ID}, selection,
                new String[]{fileName, relativePath}, null)) {
            if (cursor == null) throw new IOException("Could not inspect existing exported CSVs");
            if (!cursor.moveToFirst()) return null;
            return ContentUris.withAppendedId(collection, cursor.getLong(0));
        }
    }

    private void copyCsvsToLegacyDownloads(File[] sources) throws IOException {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File exportDirectory = new File(downloads, "iks_logs");
        if (!exportDirectory.isDirectory() && !exportDirectory.mkdirs()) {
            throw new IOException("Could not create " + exportDirectory);
        }
        for (File source : sources) {
            File destination = new File(exportDirectory, source.getName());
            try (FileInputStream input = new FileInputStream(source);
                 FileOutputStream output = new FileOutputStream(destination, false)) {
                copy(input, output);
            }
        }
    }

    private void copy(FileInputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
    }

    private void showExportFailure(Exception error) {
        android.util.Log.e("IKS_NAV", "CSV export failed", error);
        Toast.makeText(requireContext(), R.string.data_export_failed, Toast.LENGTH_LONG).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
