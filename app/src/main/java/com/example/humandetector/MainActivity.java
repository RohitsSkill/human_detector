package com.example.humandetector;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
    import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.VideoCapture;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity implements CameraService.HumanDetectionCallback {
    private static final long NO_HUMAN_TIMEOUT = TimeUnit.SECONDS.toMillis(60);
    private static final String TAG = "MainActivity";

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private static final int BACKGROUND_CAMERA_PERMISSION_REQUEST_CODE = 101;
    private static final int PERMISSION_REQUESTS = 1;

    private PreviewView previewView;
    private TextView statusText;
    private TextView recordingStatus;
    private CameraService cameraService;
    private AudioRecorder audioRecorder;
    private VideoRecorder videoRecorder;
    private Handler timeoutHandler;
    private Runnable timeoutRunnable;
    private ExecutorService cameraExecutor;
    private long recordingStartTime;

    private VideoCapture<Recorder> videoCapture;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.previewView);
        statusText = findViewById(R.id.statusText);
        recordingStatus = findViewById(R.id.recordingStatus);
        audioRecorder = new AudioRecorder();
        videoRecorder = new VideoRecorder(this, videoCapture);
        timeoutHandler = new Handler(Looper.getMainLooper());
        cameraExecutor = Executors.newSingleThreadExecutor();

        // Initialize timeout runnable
        timeoutRunnable = () -> {
            if (videoRecorder.isRecording()) {
                videoRecorder.stopRecording();
                Toast.makeText(this, "Recording saved", Toast.LENGTH_SHORT).show();
                updateRecordingStatus();
            }
        };

        // Set click listener for recordings
        statusText.setOnClickListener(v -> {
            startActivity(new Intent(this, RecordingsActivity.class));
        });

        if (!hasCameraPermission()) {
            requestCameraPermission();
        } else {
            startCamera();
        }

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    }

    private boolean hasCameraPermission() {
            return (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED);
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
//                Manifest.permission.FOREGROUND_SERVICE_CAMERA
        }, CAMERA_PERMISSION_REQUEST_CODE);

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
//        if (requestCode == BACKGROUND_CAMERA_PERMISSION_REQUEST_CODE) {
//            Intent serviceIntent = new Intent(this, ForegroundService.class);
//            ContextCompat.startForegroundService(this, serviceIntent);
//        }
    }


    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera setup error: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases(ProcessCameraProvider cameraProvider) {
        try {
            // https://www.kaggle.com/models/tensorflow/efficientdet/tfLite/lite0-detection-metadata
            cameraService = new CameraService(this, "efficientdet-tflite-lite2-detection-metadata-v1/1.tflite", this);

            Preview preview = new Preview.Builder().build();
            preview.setSurfaceProvider(previewView.getSurfaceProvider());

            ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                    .setTargetResolution(new Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build();

            imageAnalysis.setAnalyzer(cameraExecutor,
                    image -> cameraService.analyzeImage(image));


            Recorder recorder = new Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.SD))  // or HIGH
                    .setTargetVideoEncodingBitRate(1_000_000)
                    .build();
            videoCapture = VideoCapture.withOutput(recorder);
            videoRecorder.videoCapture = videoCapture;


            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(
                    (LifecycleOwner) this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis,
                    videoCapture
            );

        } catch (Exception e) {
            Log.e(TAG, "Camera bind error: " + e.getMessage());
        }
    }

    @Override
    public void onHumanDetected(boolean detected) {
        runOnUiThread(() -> {
            statusText.setText(detected ? "Status: Human detected" : "Status: No human detected");

            if (detected) {
                timeoutHandler.removeCallbacks(timeoutRunnable);
                if (!videoRecorder.isRecording()) {
                    try {
                        videoRecorder.startRecording();
                        recordingStartTime = System.currentTimeMillis();
                        updateRecordingStatus();
                        Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Log.e(TAG, "Recording error: " + e.getMessage());
                    }
                }
            } else {
                if (videoRecorder.isRecording()) {
                    timeoutHandler.postDelayed(timeoutRunnable, NO_HUMAN_TIMEOUT);
                }
            }
        });
    }

    private void updateRecordingStatus() {
        if (videoRecorder.isRecording()) {
            long elapsedSeconds = (System.currentTimeMillis() - recordingStartTime) / 1000;
            recordingStatus.setText("Recording: " + elapsedSeconds + "s");
            new Handler(Looper.getMainLooper()).postDelayed(this::updateRecordingStatus, 1000);
        } else {
            recordingStatus.setText("Recording: Off");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraService != null) {
            cameraService.shutdown();
        }
        if (videoRecorder.isRecording()) {
            videoRecorder.stopRecording();
        }
        cameraExecutor.shutdown();
    }
}