package com.example.attendancesystem.service;

import ai.onnxruntime.*;
import org.bytedeco.javacpp.indexer.FloatIndexer;
import org.bytedeco.opencv.opencv_core.*;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.global.opencv_dnn;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Service
public class FaceRecognitionService {

    private final OrtEnvironment env;
    private final OrtSession faceRecogSession;
    private final OrtSession retinaSession;

    private final Map<String, float[]> faceDatabase = new HashMap<>();
    private final List<Map<String, Object>> logs = new ArrayList<>();

    public FaceRecognitionService() throws OrtException, IOException {
        this.env = OrtEnvironment.getEnvironment();

        // Load face recognition model
        this.faceRecogSession = loadOnnxModel("models/w600k_mbf.onnx");

        // Load RetinaFace detection model
        this.retinaSession = loadOnnxModel("models/retinaface.onnx");
    }

    private OrtSession loadOnnxModel(String resourcePath) throws IOException, OrtException {
        InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath);
        if (is == null) {
            throw new RuntimeException("Model file not found: " + resourcePath);
        }
        Path tempFile = Files.createTempFile("onnx_model", ".onnx");
        Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
        return env.createSession(tempFile.toAbsolutePath().toString(), new OrtSession.SessionOptions());
    }

    /** Register student */
    public ResponseEntity<String> registerStudent(String rollNo, String name, MultipartFile file) {
        try {
            Mat img = multipartToMat(file);
            Mat face = detectAndCropFace(img);
            if (face == null) {
                return ResponseEntity.badRequest().body("No face detected for registration.");
            }
            registerFace(rollNo, face);

            Map<String, Object> log = new HashMap<>();
            log.put("rollNo", rollNo);
            log.put("name", name);
            log.put("action", "REGISTERED");
            log.put("time", new Date());
            logs.add(log);

            return ResponseEntity.ok("Student " + name + " registered successfully!");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error registering student: " + e.getMessage());
        }
    }

    /** Recognize student */
    public ResponseEntity<String> recognizeStudent(MultipartFile file, String lecture) {
        try {
            Mat img = multipartToMat(file);
            Mat face = detectAndCropFace(img);
            if (face == null) {
                return ResponseEntity.badRequest().body("No face detected for recognition.");
            }
            String rollNo = recognizeFace(face);

            Map<String, Object> log = new HashMap<>();
            log.put("rollNo", rollNo);
            log.put("lecture", lecture);
            log.put("time", new Date());
            logs.add(log);

            return ResponseEntity.ok("Recognized: " + rollNo);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error recognizing student: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> getRecognitionLogs() {
        return logs;
    }

    // =================== Core logic ===================

    private void registerFace(String rollNo, Mat faceImg) throws OrtException {
        float[] embedding = getFaceEmbedding(faceImg);
        faceDatabase.put(rollNo, embedding);
    }

    private String recognizeFace(Mat faceImg) throws OrtException {
        float[] embedding = getFaceEmbedding(faceImg);

        String bestMatch = "Unknown";
        double bestScore = -1.0;

        for (Map.Entry<String, float[]> entry : faceDatabase.entrySet()) {
            double sim = cosineSimilarity(embedding, entry.getValue());
            if (sim > bestScore) {
                bestScore = sim;
                bestMatch = entry.getKey();
            }
        }
        return bestScore > 0.5 ? bestMatch : "Unknown";
    }

    /** Run RetinaFace and crop face */
    private Mat detectAndCropFace(Mat img) throws OrtException {
        int targetSize = 640;
        Mat resized = new Mat();
        opencv_imgproc.resize(img, resized, new Size(targetSize, targetSize));

        Mat blob = opencv_dnn.blobFromImage(
                resized,
                1.0,
                new Size(targetSize, targetSize),
                new Scalar(104, 117, 123, 0),
                false, false, opencv_core.CV_32F
        );

        FloatIndexer indexer = blob.createIndexer();
        float[] inputData = new float[(int) blob.total()];
        for (int i = 0; i < inputData.length; i++) inputData[i] = indexer.get(i);
        indexer.release();

        FloatBuffer fb = FloatBuffer.wrap(inputData);
        long[] shape = new long[]{1, 3, targetSize, targetSize};
        OnnxTensor input = OnnxTensor.createTensor(env, fb, shape);

        OrtSession.Result result = retinaSession.run(Collections.singletonMap("input", input));

        // Adjust names based on your model
        float[][] bboxes = (float[][]) result.get("bbox").get().getValue();
        float[][] scores = (float[][]) result.get("conf").get().getValue();

        int bestIdx = -1;
        float bestScore = 0;
        for (int i = 0; i < scores.length; i++) {
            if (scores[i][0] > bestScore) {
                bestScore = scores[i][0];
                bestIdx = i;
            }
        }
        if (bestIdx == -1 || bestScore < 0.6) {
            return null; // no face
        }

        float[] box = bboxes[bestIdx];
        int x1 = Math.max(0, (int) box[0]);
        int y1 = Math.max(0, (int) box[1]);
        int x2 = Math.min(resized.cols() - 1, (int) box[2]);
        int y2 = Math.min(resized.rows() - 1, (int) box[3]);

        Rect rect = new Rect(x1, y1, x2 - x1, y2 - y1);
        return new Mat(resized, rect).clone();
    }

    /** Extract embeddings */
    private float[] getFaceEmbedding(Mat faceImg) throws OrtException {
        Mat resized = new Mat();
        opencv_imgproc.resize(faceImg, resized, new Size(112, 112));

        Mat blob = opencv_dnn.blobFromImage(
                resized,
                1.0 / 255.0,
                new Size(112, 112),
                new Scalar(0.0),
                true, false,
                opencv_core.CV_32F
        );

        FloatIndexer indexer = blob.createIndexer();
        float[] data = new float[(int) blob.total()];
        for (int i = 0; i < data.length; i++) data[i] = indexer.get(i);
        indexer.release();

        FloatBuffer fb = FloatBuffer.wrap(data);
        long[] shape = new long[]{1, 3, 112, 112};
        OnnxTensor input = OnnxTensor.createTensor(env, fb, shape);

        OrtSession.Result result = faceRecogSession.run(Collections.singletonMap("input", input));
        float[][] embedding = (float[][]) result.get(0).getValue();

        return l2Normalize(embedding[0]);
    }

    private float[] l2Normalize(float[] vector) {
        double sum = 0.0;
        for (float v : vector) sum += v * v;
        double norm = Math.sqrt(sum);
        float[] out = new float[vector.length];
        for (int i = 0; i < vector.length; i++) out[i] = (float) (vector[i] / norm);
        return out;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private Mat multipartToMat(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        Mat mat = new Mat(1, bytes.length, opencv_core.CV_8U);
        mat.data().put(bytes);
        return opencv_imgcodecs.imdecode(mat, opencv_imgcodecs.IMREAD_COLOR);
    }
}
