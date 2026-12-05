package com.abes.hrmsdatabase.mapper;

import com.abes.hrmsdatabase.dto.AttendanceResponseDTO;
import com.abes.hrmsdatabase.model.Attendance;
import com.abes.hrmsdatabase.model.AttendanceStatus;
import org.springframework.stereotype.Component;

@Component
public class AttendanceMapper {

    public AttendanceResponseDTO toResponseDTO(Attendance attendance) {
        AttendanceResponseDTO dto = new AttendanceResponseDTO();
        dto.setAttendanceId(attendance.getAttendanceId());
        if (attendance.getEmployee() != null) {
            dto.setEmployeeId(attendance.getEmployee().getId());
            dto.setEmployeeName(attendance.getEmployee().getName());
            dto.setDepartment(attendance.getEmployee().getDept());
        }
        dto.setAttendanceDate(attendance.getAttendancedate());
        dto.setInTime(attendance.getInTime());
        dto.setOutTime(attendance.getOutTime());
        dto.setStatus(attendance.getStatus() != null ? attendance.getStatus() : AttendanceStatus.PRESENT);
        dto.setWorkHours(attendance.getWorkHours());
        dto.setComment(attendance.getComment());
        return dto;
    }
}
