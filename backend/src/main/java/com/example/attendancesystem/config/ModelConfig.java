package com.example.attendancesystem.config;

import ai.onnxruntime.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Configuration
public class ModelConfig {

    private final OrtEnvironment env = OrtEnvironment.getEnvironment();

    @Bean
    public OrtSession retinaFaceSession() throws OrtException, IOException {
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();

        // ✅ Load from classpath resources/models/retinaface.onnx
        InputStream is = getClass().getClassLoader().getResourceAsStream("models/retinaface.onnx");
        if (is == null) {
            throw new RuntimeException("retinaface.onnx not found in resources/models/");
        }

        Path tempFile = Files.createTempFile("retinaface", ".onnx");
        Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);

        return env.createSession(tempFile.toAbsolutePath().toString(), opts);
    }
}
