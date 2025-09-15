package com.example.attendancesystem.controller;

import com.example.attendancesystem.model.Attendance;
import com.example.attendancesystem.dto.StudentDto;
import com.example.attendancesystem.service.AttendanceService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@CrossOrigin(origins = "*")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    // ✅ Mark attendance
    @PostMapping("/mark")
    public String markAttendance(@RequestParam String name,
                                 @RequestParam String rollNo,
                                 @RequestParam String lecture) {
        Attendance saved = attendanceService.markAttendance(name, rollNo, lecture);
        if (saved == null) {
            return "⚠️ Attendance already marked for " + lecture + " today";
        }
        return "✅ Attendance marked for " + name + " in " + lecture;
    }

    // ✅ Get today’s attendance (all lectures)
    @GetMapping("/today/{rollNo}")
    public List<Attendance> getTodayAttendance(@PathVariable String rollNo) {
        return attendanceService.getTodayAttendance(rollNo);
    }

    // ✅ Get specific lecture today
    @GetMapping("/{rollNo}/lecture")
    public List<Attendance> getLectureAttendance(@PathVariable String rollNo,
                                                 @RequestParam String lecture) {
        return attendanceService.getLectureAttendance(rollNo, lecture);
    }

    // ✅ Get attendance for a month (defaults to current month/year if missing)
    @GetMapping("/{rollNo}")
    public List<Attendance> getMonthlyAttendance(
            @PathVariable String rollNo,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {

        int finalMonth = (month != null) ? month : LocalDate.now().getMonthValue();
        int finalYear  = (year != null) ? year  : LocalDate.now().getYear();

        return attendanceService.getMonthlyAttendance(rollNo, finalMonth, finalYear);
    }

    // ✅ Clear attendance for student
    @DeleteMapping("/clear/{rollNo}")
    public void clearAttendance(@PathVariable String rollNo) {
        attendanceService.clearAttendance(rollNo);
    }

    // ✅ Clear all
    @DeleteMapping("/clear-all")
    public void clearAll() {
        attendanceService.clearAll();
    }

    // ✅ NEW: Get all registered students
    @GetMapping("/students")
    public List<StudentDto> getAllStudents() {
        return attendanceService.getAllStudents();
    }
}
