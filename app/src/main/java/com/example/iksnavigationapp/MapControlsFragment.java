package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class MapControlsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map_controls, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        view.findViewById(R.id.btnMapOpenPlanner).setOnClickListener(v -> host.showFeatureScreen("route_planner"));
        view.findViewById(R.id.btnMapCurrentLocation).setOnClickListener(v -> host.onMyLocationClick());
        view.findViewById(R.id.btnMapZoomIn).setOnClickListener(v -> host.zoomMap(1.5));
        view.findViewById(R.id.btnMapZoomOut).setOnClickListener(v -> host.zoomMap(1.0 / 1.5));
        refreshStatus(view);
    }

    private void refreshStatus(View view) {
        TextView status = view.findViewById(R.id.tvMapStatus);
        TextView indicator = view.findViewById(R.id.tvMapOfflineIndicator);
        boolean available = ((MainActivity) requireActivity()).isOfflineMapAvailable();
        status.setText(available ? R.string.status_map_ready : R.string.status_map_missing);
        indicator.setText(available ? R.string.offline_indicator : R.string.map_missing_indicator);
        indicator.setTextColor(getResources().getColor(
                available ? R.color.status_success : R.color.status_error, requireContext().getTheme()));
    }
}
