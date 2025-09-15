package com.example.attendancesystem.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "attendance")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String rollNo;
    private LocalDate date;
    private LocalTime time;

    // ✅ Lecture/Subject name
    private String lecture;

    public Attendance() {}

    public Attendance(String name, String rollNo, LocalDate date, LocalTime time, String lecture) {
        this.name = name;
        this.rollNo = rollNo;
        this.date = date;
        this.time = time;
        this.lecture = lecture;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRollNo() { return rollNo; }
    public void setRollNo(String rollNo) { this.rollNo = rollNo; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }

    public String getLecture() { return lecture; }
    public void setLecture(String lecture) { this.lecture = lecture; }
}
