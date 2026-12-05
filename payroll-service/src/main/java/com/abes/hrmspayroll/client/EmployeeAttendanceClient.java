package com.abes.hrmspayroll.client;

import com.abes.hrmspayroll.dto.ExternalAttendanceSummaryDTO;
import com.abes.hrmspayroll.dto.ExternalEmployeeDTO;
import com.abes.hrmspayroll.exception.DownstreamServiceException;
import com.abes.hrmspayroll.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

@Component
public class EmployeeAttendanceClient {

    private static final Logger log = LoggerFactory.getLogger(EmployeeAttendanceClient.class);

    private final RestClient restClient;
    private final String baseUrl;
    private final String internalAuthHeader;

    public EmployeeAttendanceClient(
            RestClient.Builder loadBalancedRestClientBuilder,
            @Value("${hrms.services.employee-attendance.url:http://EMPLOYEE-ATTENDANCE-SERVICE}") String baseUrl,
            @Value("${hrms.security.admin.username:admin}") String serviceUser,
            @Value("${hrms.security.admin.password:admin123}") String servicePassword) {
        this.restClient = loadBalancedRestClientBuilder.build();
        this.baseUrl = baseUrl;
        String token = Base64.getEncoder()
                .encodeToString((serviceUser + ":" + servicePassword).getBytes(StandardCharsets.UTF_8));
        this.internalAuthHeader = "Basic " + token;
    }

    public ExternalEmployeeDTO getEmployeeById(int employeeId) {
        try {
            ExternalEmployeeDTO employee = restClient.get()
                    .uri(baseUrl + "/api/employees/{empid}", employeeId)
                    .header(HttpHeaders.AUTHORIZATION, internalAuthHeader)
                    .retrieve()
                    .body(ExternalEmployeeDTO.class);
            if (employee == null) {
                throw new ResourceNotFoundException("Employee not found in Employee Service with ID: " + employeeId);
            }
            return employee;
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Employee not found in Employee Service with ID: " + employeeId);
            }
            throw new DownstreamServiceException(
                    "Employee Service returned error (" + ex.getStatusCode() + ") for employee ID: " + employeeId, ex);
        } catch (RestClientException ex) {
            log.error("Failed communicating with EMPLOYEE-ATTENDANCE-SERVICE for employeeId={}", employeeId, ex);
            throw new DownstreamServiceException(
                    "Employee/Attendance Service is currently unavailable or timed out. Please try again later.", ex);
        }
    }

    public List<ExternalEmployeeDTO> getAllEmployees() {
        try {
            List<ExternalEmployeeDTO> list = restClient.get()
                    .uri(baseUrl + "/api/employees")
                    .header(HttpHeaders.AUTHORIZATION, internalAuthHeader)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ExternalEmployeeDTO>>() {});
            return list != null ? list : List.of();
        } catch (RestClientException ex) {
            log.error("Failed fetching all employees from EMPLOYEE-ATTENDANCE-SERVICE", ex);
            throw new DownstreamServiceException(
                    "Employee/Attendance Service is currently unavailable or timed out.", ex);
        }
    }

    public ExternalAttendanceSummaryDTO getMonthlyAttendanceSummary(int employeeId, String payrollMonth) {
        try {
            ExternalAttendanceSummaryDTO summary = restClient.get()
                    .uri(baseUrl + "/api/attendance/employee/{empId}/summary?month={month}", employeeId, payrollMonth)
                    .header(HttpHeaders.AUTHORIZATION, internalAuthHeader)
                    .retrieve()
                    .body(ExternalAttendanceSummaryDTO.class);
            if (summary == null) {
                throw new DownstreamServiceException(
                        "Received empty attendance summary from Attendance Service for employee #" + employeeId, null);
            }
            return summary;
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Employee not found while fetching attendance for ID: " + employeeId);
            }
            throw new DownstreamServiceException(
                    "Attendance Service returned error (" + ex.getStatusCode() + "): " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            log.error("Failed fetching attendance summary for employeeId={} month={}", employeeId, payrollMonth, ex);
            throw new DownstreamServiceException(
                    "Attendance Service is currently unavailable or timed out. Unable to verify attendance records.", ex);
        }
    }
}
