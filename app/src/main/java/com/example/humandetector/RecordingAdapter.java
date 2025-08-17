package com.example.humandetector;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class RecordingAdapter extends RecyclerView.Adapter<RecordingAdapter.RecordingViewHolder> {
    private final List<RecordingsActivity.RecordingItem> recordings;

    public RecordingAdapter(List<RecordingsActivity.RecordingItem> recordings) {
        this.recordings = recordings;
    }

    @NonNull
    @Override
    public RecordingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recording, parent, false);
        return new RecordingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordingViewHolder holder, int position) {
        RecordingsActivity.RecordingItem item = recordings.get(position);
        holder.name.setText(item.name);
        holder.date.setText(item.date);
        holder.duration.setText(item.duration);
    }

    @Override
    public int getItemCount() {
        return recordings.size();
    }

    static class RecordingViewHolder extends RecyclerView.ViewHolder {
        TextView name;
        TextView date;
        TextView duration;

        public RecordingViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.recordingName);
            date = itemView.findViewById(R.id.recordingDate);
            duration = itemView.findViewById(R.id.recordingDuration);
        }
    }
}