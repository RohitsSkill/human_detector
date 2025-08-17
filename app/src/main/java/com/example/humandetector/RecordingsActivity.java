package com.example.humandetector;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecordingsActivity extends AppCompatActivity {
    private RecyclerView recordingsRecyclerView;
    private TextView noRecordingsText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recordings);

        recordingsRecyclerView = findViewById(R.id.recordingsRecyclerView);
        noRecordingsText = findViewById(R.id.noRecordingsText);

        loadRecordings();
    }

    private void loadRecordings() {
        File storageDir = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "HumanDetectorRecordings");

        List<RecordingItem> recordings = new ArrayList<>();

        if (storageDir.exists() && storageDir.listFiles() != null) {
            for (File file : storageDir.listFiles()) {
                if (file.getName().endsWith(".3gp")) {
                    recordings.add(new RecordingItem(
                            file.getName(),
                            new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                                    .format(new Date(file.lastModified())),
                            getDurationString(file)
                    ));
                }
            }
        }

        if (recordings.isEmpty()) {
            noRecordingsText.setVisibility(View.VISIBLE);
            recordingsRecyclerView.setVisibility(View.GONE);
        } else {
            noRecordingsText.setVisibility(View.GONE);
            recordingsRecyclerView.setVisibility(View.VISIBLE);

            RecordingAdapter adapter = new RecordingAdapter(recordings);
            recordingsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            recordingsRecyclerView.setAdapter(adapter);
        }
    }

    private String getDurationString(File file) {
        // Implement duration calculation if needed
        return "Duration: N/A";
    }

    public static class RecordingItem {
        String name;
        String date;
        String duration;

        public RecordingItem(String name, String date, String duration) {
            this.name = name;
            this.date = date;
            this.duration = duration;
        }
    }
}