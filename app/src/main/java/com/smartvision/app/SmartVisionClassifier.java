package com.smartvision.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class SmartVisionClassifier {

    private static final int IMAGE_SIZE = 224;
    private static final int NUM_CHANNELS = 3;

    private final Interpreter interpreter;
    private final List<String> labels;

    public SmartVisionClassifier(Context context) throws Exception {
        interpreter = new Interpreter(loadModelFile(context));
        labels = loadLabels(context);
    }

    private MappedByteBuffer loadModelFile(Context context) throws Exception {
        FileInputStream inputStream =
                new FileInputStream(context.getAssets().openFd("SmartVision_model.tflite").getFileDescriptor());

        FileChannel fileChannel = inputStream.getChannel();

        long startOffset =
                context.getAssets().openFd("SmartVision_model.tflite").getStartOffset();

        long declaredLength =
                context.getAssets().openFd("SmartVision_model.tflite").getDeclaredLength();

        return fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                startOffset,
                declaredLength
        );
    }

    private List<String> loadLabels(Context context) throws Exception {
        List<String> labelsList = new ArrayList<>();

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getAssets().open("labels.txt"))
        );

        String line;

        while ((line = reader.readLine()) != null) {
            labelsList.add(line.trim());
        }

        reader.close();

        return labelsList;
    }

    public Prediction classify(Bitmap bitmap) {

        Bitmap resizedBitmap = Bitmap.createScaledBitmap(
                bitmap,
                IMAGE_SIZE,
                IMAGE_SIZE,
                true
        );

        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(
                IMAGE_SIZE * IMAGE_SIZE * NUM_CHANNELS * 4
        );

        inputBuffer.order(ByteOrder.nativeOrder());

        for (int y = 0; y < IMAGE_SIZE; y++) {
            for (int x = 0; x < IMAGE_SIZE; x++) {

                int pixel = resizedBitmap.getPixel(x, y);

                float red = Color.red(pixel);
                float green = Color.green(pixel);
                float blue = Color.blue(pixel);

                inputBuffer.putFloat(red);
                inputBuffer.putFloat(green);
                inputBuffer.putFloat(blue);
            }
        }

        inputBuffer.rewind();

        float[][] output = new float[1][labels.size()];

        interpreter.run(inputBuffer, output);

        int bestIndex = 0;
        float bestConfidence = output[0][0];

        for (int i = 1; i < output[0].length; i++) {
            if (output[0][i] > bestConfidence) {
                bestConfidence = output[0][i];
                bestIndex = i;
            }
        }

        String predictedClass = labels.get(bestIndex);
        float confidence = bestConfidence * 100f;

        String severity;

        if ("Normal".equalsIgnoreCase(predictedClass)) {
            severity = "Not Applicable";
        } else if (confidence > 90f) {
            severity = "High";
        } else if (confidence >= 70f) {
            severity = "Medium";
        } else {
            severity = "Low";
        }

        return new Prediction(
                predictedClass,
                confidence,
                severity
        );
    }

    public void close() {
        interpreter.close();
    }

    public static class Prediction {

        private final String label;
        private final float confidence;
        private final String severity;

        public Prediction(
                String label,
                float confidence,
                String severity
        ) {
            this.label = label;
            this.confidence = confidence;
            this.severity = severity;
        }

        public String getLabel() {
            return label;
        }

        public float getConfidence() {
            return confidence;
        }

        public String getSeverity() {
            return severity;
        }

        public String getResult() {
            return "Detected: " + label +
                    "\nConfidence: " + String.format("%.2f", confidence) + "%" +
                    "\nSeverity: " + severity;
        }
    }
}
