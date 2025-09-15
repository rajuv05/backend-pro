package com.example.attendancesystem.controller;

import com.example.attendancesystem.service.FaceRecognitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/face")
public class FaceRecognitionController {

    private final FaceRecognitionService faceRecognitionService;

    @Autowired
    public FaceRecognitionController(FaceRecognitionService faceRecognitionService) {
        this.faceRecognitionService = faceRecognitionService;
    }

    /** Register student (roll number + name + image) */
    @PostMapping("/register")
    public ResponseEntity<String> registerStudent(
            @RequestParam("rollNo") String rollNo,
            @RequestParam("name") String name,
            @RequestParam("file") MultipartFile file) {
        return faceRecognitionService.registerStudent(rollNo, name, file);
    }

    /** Recognize student from uploaded image */
    @PostMapping("/recognize")
    public ResponseEntity<String> recognizeStudent(
            @RequestParam("file") MultipartFile file,
            @RequestParam("lecture") String lecture) {
        return faceRecognitionService.recognizeStudent(file, lecture);
    }

    /** Get recognition logs */
    @GetMapping("/logs")
    public List<Map<String, Object>> getLogs() {
        return faceRecognitionService.getRecognitionLogs();
    }
}
