package com.abes.hrmsdatabase.service;

import com.abes.hrmsdatabase.dto.EmployeeRequestDTO;
import com.abes.hrmsdatabase.dto.EmployeeResponseDTO;
import com.abes.hrmsdatabase.exception.DuplicateResourceException;
import com.abes.hrmsdatabase.exception.ResourceNotFoundException;
import com.abes.hrmsdatabase.mapper.EmployeeMapper;
import com.abes.hrmsdatabase.model.Employee;
import com.abes.hrmsdatabase.model.EmploymentStatus;
import com.abes.hrmsdatabase.repository.AttendenceRepository;
import com.abes.hrmsdatabase.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;
    private final AttendenceRepository attendenceRepository;
    private final EmployeeMapper employeeMapper;

    public EmployeeService(EmployeeRepository employeeRepository,
                           AttendenceRepository attendenceRepository,
                           EmployeeMapper employeeMapper) {
        this.employeeRepository = employeeRepository;
        this.attendenceRepository = attendenceRepository;
        this.employeeMapper = employeeMapper;
    }

    // Legacy compatibility method used by /v1/user/addemp
    @Transactional
    public Employee registerEmployee(Employee employee) {
        if (employee.getId() == null || employee.getId() <= 0) {
            employee.setId(employeeRepository.findMaxEmployeeId() + 1);
        }
        if (employee.getEmploymentStatus() == null) {
            employee.setEmploymentStatus(EmploymentStatus.ACTIVE);
        }
        log.info("Registering employee ID={} name={}", employee.getId(), employee.getName());
        return employeeRepository.save(employee);
    }

    @Transactional
    public EmployeeResponseDTO createEmployee(EmployeeRequestDTO request) {
        int resolvedId = (request.getId() != null && request.getId() > 0)
                ? request.getId()
                : employeeRepository.findMaxEmployeeId() + 1;

        if (employeeRepository.existsById(resolvedId)) {
            throw new DuplicateResourceException("Employee already exists with ID: " + resolvedId);
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && employeeRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email is already registered: " + request.getEmail().trim());
        }

        Employee entity = employeeMapper.toEntity(request);
        entity.setId(resolvedId);
        Employee saved = employeeRepository.save(entity);
        log.info("Created employee ID={} ({}) in department {}", saved.getId(), saved.getName(), saved.getDept());
        return employeeMapper.toResponseDTO(saved);
    }

    // Legacy compatibility method used by /v1/user/findbyid/{empid}
    @Transactional(readOnly = true)
    public Employee getEmpById(int empid) {
        return employeeRepository.findById(empid).orElse(null);
    }

    @Transactional(readOnly = true)
    public EmployeeResponseDTO getEmployeeById(int empid) {
        Employee employee = employeeRepository.findById(empid)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + empid));
        return employeeMapper.toResponseDTO(employee);
    }

    // Legacy compatibility method used by /v1/user/all
    @Transactional(readOnly = true)
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponseDTO> getAllEmployeeDTOs() {
        return employeeRepository.findAll().stream()
                .map(employeeMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponseDTO> getEmployeesByStatus(EmploymentStatus status) {
        return employeeRepository.findByEmploymentStatus(status).stream()
                .map(employeeMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponseDTO> getEmployeesByDepartment(String department) {
        return employeeRepository.findByDeptIgnoreCase(department).stream()
                .map(employeeMapper::toResponseDTO)
                .toList();
    }

    @Transactional
    public EmployeeResponseDTO updateEmployee(int empid, EmployeeRequestDTO request) {
        Employee existing = employeeRepository.findById(empid)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + empid));

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            employeeRepository.findByEmailIgnoreCase(request.getEmail().trim())
                    .filter(found -> !found.getId().equals(empid))
                    .ifPresent(found -> {
                        throw new DuplicateResourceException("Email is already used by employee ID: " + found.getId());
                    });
        }

        employeeMapper.updateEntity(existing, request);
        Employee saved = employeeRepository.save(existing);
        log.info("Updated employee ID={}", empid);
        return employeeMapper.toResponseDTO(saved);
    }

    // Legacy compatibility method used by /v1/user/deletebyid/{empid}
    @Transactional
    public String deleteById(int empid) {
        if (!employeeRepository.existsById(empid)) {
            return "Employee not found";
        }
        attendenceRepository.deleteByEmployee_Id(empid);
        employeeRepository.deleteById(empid);
        log.info("Deleted employee ID={} and associated attendance records", empid);
        return "Employee removed successfully";
    }

    @Transactional
    public void deleteEmployee(int empid) {
        if (!employeeRepository.existsById(empid)) {
            throw new ResourceNotFoundException("Employee not found with ID: " + empid);
        }
        attendenceRepository.deleteByEmployee_Id(empid);
        employeeRepository.deleteById(empid);
        log.info("Deleted employee ID={}", empid);
    }
}
