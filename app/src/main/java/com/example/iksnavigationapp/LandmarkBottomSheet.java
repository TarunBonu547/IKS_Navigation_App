package com.example.iksnavigationapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LandmarkBottomSheet extends BottomSheetDialogFragment {

    private List<Landmark> allLandmarks;
    private List<Landmark> filteredLandmarks;
    private LandmarkAdapter adapter;
    private OnLandmarkSelectedListener listener;

    public interface OnLandmarkSelectedListener {
        void onLandmarkSelected(Landmark landmark);
    }

    public static LandmarkBottomSheet newInstance(List<Landmark> landmarks) {
        LandmarkBottomSheet fragment = new LandmarkBottomSheet();
        fragment.allLandmarks = landmarks;
        fragment.filteredLandmarks = new ArrayList<>(landmarks);
        return fragment;
    }

    public void setOnLandmarkSelectedListener(OnLandmarkSelectedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.bottom_sheet_landmarks, container, false);

        SearchView searchView = v.findViewById(R.id.searchLandmarks);
        RecyclerView recyclerView = v.findViewById(R.id.rvLandmarks);

        adapter = new LandmarkAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filter(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filter(newText);
                return true;
            }
        });

        return v;
    }

    private void filter(String query) {
        if (allLandmarks == null || filteredLandmarks == null || adapter == null) return;
        String normalizedQuery = query == null ? "" : query.trim();
        int oldSize = filteredLandmarks.size();
        filteredLandmarks.clear();
        if (normalizedQuery.isEmpty()) {
            filteredLandmarks.addAll(allLandmarks);
        } else {
            for (Landmark l : allLandmarks) {
                String name = l.name == null ? "" : l.name;
                if (name.toLowerCase(Locale.ROOT).contains(normalizedQuery.toLowerCase(Locale.ROOT))) {
                    filteredLandmarks.add(l);
                }
            }
        }
        int newSize = filteredLandmarks.size();
        if (oldSize > 0) {
            adapter.notifyItemRangeRemoved(0, oldSize);
        }
        if (newSize > 0) {
            adapter.notifyItemRangeInserted(0, newSize);
        }
    }

    private class LandmarkAdapter extends RecyclerView.Adapter<LandmarkAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_landmark, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Landmark l = filteredLandmarks.get(position);
            holder.tvName.setText(l.name);
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onLandmarkSelected(l);
                dismiss();
            });
        }

        @Override
        public int getItemCount() {
            return filteredLandmarks.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvLandmarkName);
            }
        }
    }
}
