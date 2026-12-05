package com.abes.hrmsdatabase.model;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity(name = "attendance")
@Table(
        name = "attendance",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_attendance_emp_date",
                columnNames = {"empid", "attendancedate"}
        )
)
public class Attendance {

    @Id
    @Column(name = "attendanceid", nullable = false, unique = true)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long attendanceId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "empid", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate attendancedate;

    @Column(name = "in_time")
    private LocalDateTime inTime;

    @Column(name = "out_time")
    private LocalDateTime outTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 25)
    private AttendanceStatus status = AttendanceStatus.PRESENT;

    @Column(name = "work_hours")
    private Double workHours;

    private String comment;

    public Attendance() {
    }

    public Attendance(long attendanceId, Employee employee, LocalDate attendancedate,
                      LocalDateTime inTime, LocalDateTime outTime, String comment) {
        this.attendanceId = attendanceId;
        this.employee = employee;
        this.attendancedate = attendancedate;
        this.inTime = inTime;
        this.outTime = outTime;
        this.comment = comment;
        this.status = AttendanceStatus.PRESENT;
        recalculateWorkHours();
    }

    @PrePersist
    @PreUpdate
    public void onSave() {
        if (this.status == null) {
            this.status = AttendanceStatus.PRESENT;
        }
        recalculateWorkHours();
    }

    public void recalculateWorkHours() {
        if (this.inTime != null && this.outTime != null && !this.outTime.isBefore(this.inTime)) {
            long minutes = Duration.between(this.inTime, this.outTime).toMinutes();
            this.workHours = Math.round((minutes / 60.0) * 100.0) / 100.0;
        }
    }

    public long getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(long attendanceId) {
        this.attendanceId = attendanceId;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public LocalDate getAttendancedate() {
        return attendancedate;
    }

    public void setAttendancedate(LocalDate attendancedate) {
        this.attendancedate = attendancedate;
    }

    public void setAttendenceDate(LocalDate date) {
        this.attendancedate = date;
    }

    public LocalDateTime getInTime() {
        return inTime;
    }

    public void setInTime(LocalDateTime inTime) {
        this.inTime = inTime;
        recalculateWorkHours();
    }

    public LocalDateTime getOutTime() {
        return outTime;
    }

    public void setOutTime(LocalDateTime outTime) {
        this.outTime = outTime;
        recalculateWorkHours();
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public Double getWorkHours() {
        return workHours;
    }

    public void setWorkHours(Double workHours) {
        this.workHours = workHours;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
