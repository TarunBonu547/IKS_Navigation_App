package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class RoutePlannerFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_route_planner, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity host = (MainActivity) requireActivity();
        view.findViewById(R.id.btnPlannerClose).setOnClickListener(v -> host.showMapScreen());
        view.findViewById(R.id.cardPlannerStart).setOnClickListener(v -> host.beginPlannerPointSelection(true));
        view.findViewById(R.id.cardPlannerEnd).setOnClickListener(v -> host.beginPlannerPointSelection(false));
        view.findViewById(R.id.btnPlannerSelectStart).setOnClickListener(v -> host.beginPlannerPointSelection(true));
        view.findViewById(R.id.btnPlannerSelectEnd).setOnClickListener(v -> host.beginPlannerPointSelection(false));
        view.findViewById(R.id.btnPlannerSwap).setOnClickListener(v -> host.swapRouteEndpoints());
        view.findViewById(R.id.btnPlannerCalculate).setOnClickListener(v -> host.calculateRoutes());
        view.findViewById(R.id.cardPlannerRouteSiddhanta).setOnClickListener(v -> host.selectRoute(0));
        view.findViewById(R.id.cardPlannerRouteShortest).setOnClickListener(v -> host.selectRoute(1));
        view.findViewById(R.id.cardPlannerRouteAlternative).setOnClickListener(v -> host.selectRoute(2));
        view.findViewById(R.id.btnPlannerStartNavigation).setOnClickListener(v -> host.startNavigation());
        refresh();
    }

    void refresh() {
        if (!isAdded() || getView() == null) return;
        MainActivity host = (MainActivity) requireActivity();
        ((TextView) getView().findViewById(R.id.tvPlannerStart)).setText(host.getPlannerStartLabel());
        ((TextView) getView().findViewById(R.id.tvPlannerEnd)).setText(host.getPlannerEndLabel());
        ((TextView) getView().findViewById(R.id.tvPlannerEngineStatus)).setText(host.isRoutingEngineReady()
                ? R.string.status_routing_ready : R.string.status_routing_loading);
        ((TextView) getView().findViewById(R.id.tvPlannerRouteSiddhanta))
                .setText(host.getPlannerRouteSummary(0));
        ((TextView) getView().findViewById(R.id.tvPlannerRouteShortest))
                .setText(host.getPlannerRouteSummary(1));
        ((TextView) getView().findViewById(R.id.tvPlannerRouteAlternative))
                .setText(host.getPlannerRouteSummary(2));
        getView().findViewById(R.id.btnPlannerStartNavigation)
                .setEnabled(host.hasRoutes() && host.hasRouteEndpoints());

        int selectedRoute = host.getSelectedRouteIndex();
        getView().findViewById(R.id.cardPlannerRouteSiddhanta)
                .setAlpha(selectedRoute == 0 ? 1f : 0.72f);
        getView().findViewById(R.id.cardPlannerRouteShortest)
                .setAlpha(selectedRoute == 1 ? 1f : 0.72f);
        getView().findViewById(R.id.cardPlannerRouteAlternative)
                .setAlpha(selectedRoute == 2 ? 1f : 0.72f);
    }
}
