package com.example.humandetector;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.ops.ResizeOp;
import org.tensorflow.lite.task.core.BaseOptions;
import org.tensorflow.lite.task.vision.detector.Detection;
import org.tensorflow.lite.task.vision.detector.ObjectDetector;

import java.io.IOException;
import java.util.List;

public class ObjectDetectorHelper {
    private static final String TAG = "ObjectDetectorHelper";
    private static final float HUMAN_SCORE_THRESHOLD = 0.7f;
    private static final String HUMAN_LABEL = "person";

    private final ObjectDetector detector;
    private final ImageProcessor imageProcessor;

    public ObjectDetectorHelper(Context context, String modelPath) throws IOException {
        // Configure the detector options
        BaseOptions baseOptions = BaseOptions.builder()
                .setNumThreads(4)  // Use 4 threads for optimal performance
                .build();

        ObjectDetector.ObjectDetectorOptions options =
                ObjectDetector.ObjectDetectorOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setScoreThreshold(0.5f)  // Minimum confidence score
                        .setMaxResults(5)         // Maximum number of results
                        .build();

        // Create detector instance
        detector = ObjectDetector.createFromFileAndOptions(
                context,
                modelPath,
                options);

        // Create image processor to resize input
        imageProcessor = new ImageProcessor.Builder()
                .add(new ResizeOp(320, 320, ResizeOp.ResizeMethod.BILINEAR))
                .build();
    }

    public boolean containsHuman(Bitmap bitmap) {
        try {
            // Preprocess the image
            TensorImage tensorImage = TensorImage.fromBitmap(bitmap);
            tensorImage = imageProcessor.process(tensorImage);

            // Run detection
            List<Detection> detections = detector.detect(tensorImage);

            // Check for human presence
            for (Detection detection : detections) {
                if (!detection.getCategories().isEmpty() && detection.getCategories().get(0).getLabel().equals(HUMAN_LABEL)){
                    Log.d(TAG, "containsHuman: " + detection.getCategories().get(0).getLabel() + ":: Score: " + detection.getCategories().get(0).getScore());
                }
                if (!detection.getCategories().isEmpty() &&
                        detection.getCategories().get(0).getLabel().equals(HUMAN_LABEL) &&
                        detection.getCategories().get(0).getScore() >= HUMAN_SCORE_THRESHOLD) {
                    return true;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Detection error: " + e.getMessage());
        }
        return false;
    }

    public void close() {
        if (detector != null) {
            detector.close();
        }
    }
}