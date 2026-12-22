package com.smartvision.app;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class SmartVisionClassifier {

    private static final int IMAGE_SIZE = 224;
    private static final int NUM_CLASSES = 4;

    private Interpreter interpreter;
    private final List<String> labels = new ArrayList<>();

    public SmartVisionClassifier(Context context) throws IOException {
        MappedByteBuffer modelBuffer = loadModelFile(context);
        interpreter = new Interpreter(modelBuffer);
        loadLabels(context);
    }

    private MappedByteBuffer loadModelFile(Context context)
            throws IOException {

        AssetFileDescriptor fd =
                context.getAssets().openFd("SmartVision_model.tflite");

        FileInputStream inputStream =
                new FileInputStream(fd.getFileDescriptor());

        FileChannel channel = inputStream.getChannel();

        MappedByteBuffer buffer = channel.map(
                FileChannel.MapMode.READ_ONLY,
                fd.getStartOffset(),
                fd.getDeclaredLength()
        );

        channel.close();
        inputStream.close();
        fd.close();

        return buffer;
    }

    private void loadLabels(Context context) throws IOException {

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        context.getAssets().open("labels.txt")
                )
        );

        String line;

        while ((line = reader.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                labels.add(line.trim());
            }
        }

        reader.close();

        if (labels.size() != NUM_CLASSES) {
            throw new IOException("Incorrect number of labels");
        }
    }

    public Prediction classify(Bitmap bitmap) {

        Bitmap resized = Bitmap.createScaledBitmap(
                bitmap, IMAGE_SIZE, IMAGE_SIZE, true
        );

        float[][][][] input =
                new float[1][IMAGE_SIZE][IMAGE_SIZE][3];

        for (int y = 0; y < IMAGE_SIZE; y++) {
            for (int x = 0; x < IMAGE_SIZE; x++) {

                int pixel = resized.getPixel(x, y);

                input[0][y][x][0] = (pixel >> 16) & 0xFF;
                input[0][y][x][1] = (pixel >> 8) & 0xFF;
                input[0][y][x][2] = pixel & 0xFF;
            }
        }

        float[][] output = new float[1][NUM_CLASSES];

        interpreter.run(input, output);

        int bestIndex = 0;
        float bestConfidence = output[0][0];

        for (int i = 1; i < NUM_CLASSES; i++) {
            if (output[0][i] > bestConfidence) {
                bestConfidence = output[0][i];
                bestIndex = i;
            }
        }

        float confidence = bestConfidence * 100f;

        String severity;

        if (confidence > 90f) {
            severity = "High";
        } else if (confidence >= 70f) {
            severity = "Medium";
        } else {
            severity = "Low";
        }

        return new Prediction(
                labels.get(bestIndex),
                confidence,
                severity
        );
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
        }
    }

    public static class Prediction {

        public String label;
        public float confidence;
        public String severity;

        public Prediction(String label, float confidence, String severity) {
            this.label = label;
            this.confidence = confidence;
            this.severity = severity;
        }

        public String getResult() {
            return "Detected: " + label
                    + "\nConfidence: " + String.format("%.2f%%", confidence)
                    + "\nSeverity: " + severity;
        }
    }
}
