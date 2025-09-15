package com.example.attendancesystem.service;

import com.example.attendancesystem.model.Attendance;
import com.example.attendancesystem.repository.AttendanceRepository;
import com.example.attendancesystem.dto.StudentDto;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;

    public AttendanceService(AttendanceRepository attendanceRepository) {
        this.attendanceRepository = attendanceRepository;
    }

    // ✅ Mark attendance if not already marked today for this lecture
    public Attendance markAttendance(String name, String rollNo, String lecture) {
        LocalDate today = LocalDate.now();

        boolean alreadyMarked = attendanceRepository
                .findByRollNoAndDate(rollNo, today)
                .stream()
                .anyMatch(a -> a.getLecture().equalsIgnoreCase(lecture));

        if (alreadyMarked) {
            return null; // Already marked
        }

        Attendance attendance = new Attendance(
                name,
                rollNo,
                today,
                LocalDateTime.now().toLocalTime(),
                lecture
        );

        return attendanceRepository.save(attendance);
    }

    // ✅ Get today’s attendance for rollNo
    public List<Attendance> getTodayAttendance(String rollNo) {
        return attendanceRepository.findByRollNoAndDate(rollNo, LocalDate.now());
    }

    // ✅ Get attendance for specific lecture today
    public List<Attendance> getLectureAttendance(String rollNo, String lecture) {
        return attendanceRepository.findByRollNoAndDate(rollNo, LocalDate.now())
                .stream()
                .filter(a -> a.getLecture().equalsIgnoreCase(lecture))
                .toList();
    }

    // ✅ Get monthly attendance (filtered by month/year)
    public List<Attendance> getMonthlyAttendance(String rollNo, int month, int year) {
        return attendanceRepository.findByRollNoAndMonthAndYear(rollNo, month, year);
    }

    // ✅ Clear all attendance for one student
    public void clearAttendance(String rollNo) {
        List<Attendance> records = attendanceRepository.findAll()
                .stream()
                .filter(a -> a.getRollNo().equals(rollNo))
                .toList();
        attendanceRepository.deleteAll(records);
    }

    // ✅ Clear all attendance
    public void clearAll() {
        attendanceRepository.deleteAll();
    }

    // ✅ NEW: Get all students (rollNo + name) from attendance records
    public List<StudentDto> getAllStudents() {
        return attendanceRepository.findAll()
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        Attendance::getRollNo,
                        Attendance::getName,
                        (existing, replacement) -> existing // keep first if duplicate
                ))
                .entrySet()
                .stream()
                .map(entry -> new StudentDto(entry.getKey(), entry.getValue()))
                .toList();
    }
}
