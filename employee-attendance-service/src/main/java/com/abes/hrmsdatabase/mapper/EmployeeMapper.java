package com.abes.hrmsdatabase.mapper;

import com.abes.hrmsdatabase.dto.EmployeeRequestDTO;
import com.abes.hrmsdatabase.dto.EmployeeResponseDTO;
import com.abes.hrmsdatabase.model.Employee;
import com.abes.hrmsdatabase.model.EmploymentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class EmployeeMapper {

    public Employee toEntity(EmployeeRequestDTO dto) {
        Employee employee = new Employee();
        if (dto.getId() != null) {
            employee.setId(dto.getId());
        }
        employee.setName(dto.getName().trim());
        employee.setDept(dto.getDept().trim());
        employee.setProgStack(dto.getProgStack() != null ? dto.getProgStack().trim() : null);
        employee.setDesignation(dto.getDesignation() != null && !dto.getDesignation().isBlank()
                ? dto.getDesignation().trim() : "Employee");
        employee.setEmail(dto.getEmail() != null && !dto.getEmail().isBlank()
                ? dto.getEmail().trim().toLowerCase() : null);
        employee.setJoiningDate(dto.getJoiningDate() != null ? dto.getJoiningDate() : LocalDate.now());
        employee.setEmploymentStatus(dto.getEmploymentStatus() != null
                ? dto.getEmploymentStatus() : EmploymentStatus.ACTIVE);
        employee.setBaseMonthlySalary(dto.getBaseMonthlySalary());
        employee.setBankAccountNumber(dto.getBankAccountNumber());
        employee.setPanNumber(dto.getPanNumber());
        return employee;
    }

    public void updateEntity(Employee employee, EmployeeRequestDTO dto) {
        employee.setName(dto.getName().trim());
        employee.setDept(dto.getDept().trim());
        if (dto.getProgStack() != null) {
            employee.setProgStack(dto.getProgStack().trim());
        }
        if (dto.getDesignation() != null && !dto.getDesignation().isBlank()) {
            employee.setDesignation(dto.getDesignation().trim());
        }
        if (dto.getEmail() != null) {
            employee.setEmail(dto.getEmail().isBlank() ? null : dto.getEmail().trim().toLowerCase());
        }
        if (dto.getJoiningDate() != null) {
            employee.setJoiningDate(dto.getJoiningDate());
        }
        if (dto.getEmploymentStatus() != null) {
            employee.setEmploymentStatus(dto.getEmploymentStatus());
        }
        if (dto.getBaseMonthlySalary() != null) {
            employee.setBaseMonthlySalary(dto.getBaseMonthlySalary());
        }
        if (dto.getBankAccountNumber() != null) {
            employee.setBankAccountNumber(dto.getBankAccountNumber());
        }
        if (dto.getPanNumber() != null) {
            employee.setPanNumber(dto.getPanNumber());
        }
    }

    public EmployeeResponseDTO toResponseDTO(Employee employee) {
        EmployeeResponseDTO dto = new EmployeeResponseDTO();
        dto.setId(employee.getId());
        dto.setName(employee.getName());
        dto.setDept(employee.getDept());
        dto.setProgStack(employee.getProgStack());
        dto.setDesignation(employee.getDesignation() != null ? employee.getDesignation() : "Employee");
        dto.setEmail(employee.getEmail());
        dto.setJoiningDate(employee.getJoiningDate());
        dto.setEmploymentStatus(employee.getEmploymentStatus() != null
                ? employee.getEmploymentStatus() : EmploymentStatus.ACTIVE);
        dto.setBaseMonthlySalary(employee.getBaseMonthlySalary());
        dto.setBankAccountNumber(employee.getBankAccountNumber());
        dto.setPanNumber(employee.getPanNumber());
        dto.setCreatedAt(employee.getCreatedAt());
        dto.setUpdatedAt(employee.getUpdatedAt());
        return dto;
    }
}
