package com.example.humandetector;

import android.media.MediaRecorder;
import android.os.Environment;
import android.util.Log;
import android.view.Surface;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AudioRecorder {
    private static final String TAG = "AudioRecorder";
    private MediaRecorder recorder;
    private File recordingFile;
    private boolean isRecording = false;

//    public AudioRecorder(MediaRecorder recorder){
//        this.recorder = recorder;
//    }
    public void startRecording() throws IOException {
        if (isRecording) return;

        recordingFile = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "humendetector");
        if (!recordingFile.exists()) {
            boolean created = recordingFile.mkdirs();
            if (!created) {
                Log.e("humendetector", "Failed to create directory: " + recordingFile.getAbsolutePath());
            }
        }

        recorder = new MediaRecorder();
        recordingFile = new File(recordingFile, "motion_" + System.currentTimeMillis() + ".mp4");
        recorder.setOutputFile(recordingFile.getAbsolutePath());
        recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
        recorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);


        try {
            recorder.prepare();
            recorder.start();
            isRecording = true;
            Log.d(TAG, "Recording started: " + recordingFile.getAbsolutePath());
        } catch (IOException e) {
            Log.e(TAG, "Recording prepare failed: " + e.getMessage());
            throw e;
        }
    }

    public void stopRecording() {
        if (!isRecording) return;

        try {
            recorder.stop();
            recorder.reset();
            recorder.release();
            recorder = null;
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