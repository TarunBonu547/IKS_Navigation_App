package com.example.iksnavigationapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.graphhopper.ResponsePath;
import java.util.List;
import java.util.Locale;

public class RouteStreamAdapter extends RecyclerView.Adapter<RouteStreamAdapter.ViewHolder> {

    private final List<ResponsePath> paths;
    private final OnRouteSelectedListener listener;
    private int selectedIndex = 0;

    public interface OnRouteSelectedListener {
        void onRouteSelected(int index);
    }

    public RouteStreamAdapter(List<ResponsePath> paths, OnRouteSelectedListener listener) {
        this.paths = paths;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ResponsePath path = paths.get(position);
        double distKm = path.getDistance() / 1000.0;
        long min = path.getTime() / 60000;
        double yojanas = distKm / 8.0;
        
        boolean isIks = (position == 1 && paths.size() > 1);
        boolean isShortest = (position == 0);

        if (isIks) {
            holder.text1.setText(String.format(Locale.US, "SHUBHA_MARGA: %.2f YJ", yojanas));
            holder.text1.setTextColor(Color.parseColor("#FF9933")); // Saffron
            holder.text2.setText(holder.itemView.getContext().getString(R.string.route_desc_auspicious));
        } else {
            holder.text1.setText(String.format(Locale.US, "LAGHU_MARGA: %.1f km", distKm));
            holder.text1.setTextColor(Color.GRAY);
            holder.text2.setText(holder.itemView.getContext().getString(R.string.route_desc_shortest));
        }
        
        if (position == selectedIndex) {
            holder.itemView.setBackgroundColor(Color.parseColor("#1A808080"));
        } else {
            holder.itemView.setBackgroundColor(Color.TRANSPARENT);
        }
        
        holder.itemView.setOnClickListener(v -> {
            int currentPos = holder.getAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION) {
                int oldIndex = selectedIndex;
                selectedIndex = currentPos;
                if (oldIndex != selectedIndex && oldIndex >= 0 && oldIndex < paths.size()) {
                    notifyItemChanged(oldIndex);
                }
                notifyItemChanged(selectedIndex);
                listener.onRouteSelected(currentPos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return paths.size();
    }

    public void setSelectedIndex(int index) {
        if (paths.isEmpty()) return;
        if (index < 0 || index >= paths.size()) return;
        int oldIndex = selectedIndex;
        selectedIndex = index;
        if (oldIndex >= 0 && oldIndex < paths.size()) {
            notifyItemChanged(oldIndex);
        }
        notifyItemChanged(selectedIndex);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView text1, text2;
        ViewHolder(View itemView) {
            super(itemView);
            text1 = itemView.findViewById(android.R.id.text1);
            text2 = itemView.findViewById(android.R.id.text2);
        }
    }
}
