package com.example.humandetector;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.MediaStoreOutputOptions;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;

public class VideoRecorder {

    private static final String TAG = "AudioRecorder";
//    private MediaRecorder recorder;
    private File recordingFile;
    private boolean isRecording = false;
    private Recording currentRecording;
    private Context context;
    public VideoCapture<Recorder> videoCapture;

    public VideoRecorder(Context context, VideoCapture<Recorder> videoCapture) {
        this.context = context;
        this.videoCapture = videoCapture;
    }

    public void startRecording() throws IOException {
        if (isRecording) return;

        recordingFile = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "humendetector");
        if (!recordingFile.exists()) {
            boolean created = recordingFile.mkdirs();
            if (!created) {
                Log.e("humendetector", "Failed to create directory: " + recordingFile.getAbsolutePath());
            }
        }
        String filename = "motion_" + System.currentTimeMillis() + ".mp4";
        recordingFile = new File(recordingFile, filename);

        FileOutputOptions outputOptions = new FileOutputOptions.Builder(recordingFile).build();
//        MediaStoreOutputOptions outputOptions = new MediaStoreOutputOptions.Builder(
//                this.context.getContentResolver(),
//                MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
//                .setContentValues(new ContentValues() {{
//                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
//                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
//                }})
//                .build();

        if (ActivityCompat.checkSelfPermission(this.context, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        currentRecording = videoCapture.getOutput()
                .prepareRecording(this.context, outputOptions)
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(this.context), videoRecordEvent -> {
                    if (videoRecordEvent instanceof VideoRecordEvent.Start) {
                        Log.d(TAG, "Recording started");
                    } else if (videoRecordEvent instanceof VideoRecordEvent.Finalize) {
                        Log.d(TAG, "Recording saved");
                    }
                });
        isRecording = true;
    }

    public void stopRecording() {
        if (!isRecording) return;

        try {
            currentRecording.stop();
            currentRecording = null;

            isRecording = false;
            Log.d(TAG, "Recording stopped: " + recordingFile.getAbsolutePath());
        } catch (Exception e) {
            Log.e(TAG, "Recording stop failed: " + e.getMessage());
        }
    }

    public boolean isRecording() {
        return isRecording;
    }

    public File getRecordingFile() {
        return recordingFile;
    }

}
