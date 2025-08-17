package com.example.humandetector;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.media.Image;
import android.util.Size;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraService {
    public interface HumanDetectionCallback {
        void onHumanDetected(boolean detected);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ObjectDetectorHelper detector;
    private final HumanDetectionCallback callback;
    private volatile boolean isProcessing = false;

    public CameraService(Context context, String modelPath, HumanDetectionCallback callback)
            throws Exception {
        this.detector = new ObjectDetectorHelper(context, modelPath);
        this.callback = callback;
    }

    public void analyzeImage(ImageProxy imageProxy) {
        if (isProcessing || imageProxy.getFormat() != ImageFormat.YUV_420_888) {
            imageProxy.close();
            return;
        }

        isProcessing = true;
        executor.execute(() -> {
            try {
                Bitmap bitmap = yuv420ToBitmap(imageProxy);
                boolean humanDetected = detector.containsHuman(bitmap);
                callback.onHumanDetected(humanDetected);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                imageProxy.close();
                isProcessing = false;
            }
        });
    }

    private Bitmap yuv420ToBitmap(ImageProxy imageProxy) {
        Image image = imageProxy.getImage();
        if (image == null) return null;

        Image.Plane[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];
        yBuffer.get(nv21, 0, ySize);
        vBuffer.get(nv21, ySize, vSize);
        uBuffer.get(nv21, ySize + vSize, uSize);

        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                image.getWidth(), image.getHeight(), null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, yuvImage.getWidth(), yuvImage.getHeight()), 75, out);
        byte[] imageBytes = out.toByteArray();
        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
    }

    public void shutdown() {
        executor.shutdown();
        detector.close();
    }
}