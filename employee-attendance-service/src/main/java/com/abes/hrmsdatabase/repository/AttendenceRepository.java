package com.abes.hrmsdatabase.repository;

import com.abes.hrmsdatabase.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendenceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByEmployee_IdAndAttendancedate(Integer employeeId, LocalDate attendancedate);

    Optional<Attendance> findByEmployee_IdAndAttendancedate(Integer employeeId, LocalDate attendancedate);

    List<Attendance> findByEmployee_IdOrderByAttendancedateDesc(Integer employeeId);

    List<Attendance> findByAttendancedateOrderByEmployee_IdAsc(LocalDate attendancedate);

    List<Attendance> findByEmployee_IdAndAttendancedateBetweenOrderByAttendancedateAsc(
            Integer employeeId, LocalDate startDate, LocalDate endDate);

    void deleteByEmployee_Id(Integer employeeId);
}
