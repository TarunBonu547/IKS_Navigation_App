package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class LiveNavigationFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_live_navigation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        view.findViewById(R.id.btnLivePause).setOnClickListener(v -> host.toggleNavigationPaused());
        view.findViewById(R.id.btnLiveRecenter).setOnClickListener(v -> host.recenterNavigationMap());
        view.findViewById(R.id.btnLiveEnd).setOnClickListener(v -> host.endNavigation());
        view.findViewById(R.id.btnLivePlanRoute).setOnClickListener(v -> host.showFeatureScreen("route_planner"));
        refresh();
    }

    void refresh() {
        if (!isAdded() || getView() == null) return;
        MainActivity host = (MainActivity) requireActivity();
        boolean active = host.isNavigationActive();

        ((TextView) getView().findViewById(R.id.tvLiveNavigationState))
                .setText(active ? R.string.live_navigation_active : R.string.live_navigation_inactive);
        ((TextView) getView().findViewById(R.id.tvLiveNavigationInstruction))
                .setText(active ? R.string.live_follow_route : R.string.live_no_active_route);
        ((TextView) getView().findViewById(R.id.tvLiveRemaining))
                .setText(host.getRemainingDistanceLabel());
        ((TextView) getView().findViewById(R.id.tvLiveHeading))
                .setText(host.getLiveHeadingLabel());
        ((TextView) getView().findViewById(R.id.tvLiveSteps))
                .setText(getString(R.string.live_steps_count, host.getStepCount()));
        ((TextView) getView().findViewById(R.id.btnLivePause))
                .setText(host.isNavigationPaused() ? R.string.live_resume : R.string.live_pause);

        int controlsVisibility = active ? View.VISIBLE : View.GONE;
        getView().findViewById(R.id.btnLivePause).setVisibility(controlsVisibility);
        getView().findViewById(R.id.btnLiveRecenter).setVisibility(controlsVisibility);
        getView().findViewById(R.id.btnLiveEnd).setVisibility(controlsVisibility);
        getView().findViewById(R.id.btnLivePlanRoute).setVisibility(active ? View.GONE : View.VISIBLE);
    }
}
