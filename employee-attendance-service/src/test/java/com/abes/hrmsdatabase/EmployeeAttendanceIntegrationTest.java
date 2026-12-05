package com.abes.hrmsdatabase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hrms_emp_int;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "eureka.client.enabled=false"
})
class EmployeeAttendanceIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldRegisterEmployeeMarkAttendanceAndCalculateMonthlySummary() throws Exception {
        String empJson = """
                {
                  "id": 501,
                  "name": "Aarav Sharma",
                  "dept": "Engineering",
                  "designation": "Backend Engineer",
                  "email": "aarav.sharma@peopledesk.io",
                  "joiningDate": "2026-01-15",
                  "employmentStatus": "ACTIVE",
                  "baseMonthlySalary": 85000.00
                }
                """;

        mockMvc.perform(post("/api/employees")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(501))
                .andExpect(jsonPath("$.name").value("Aarav Sharma"));

        // Mark attendance on 2026-11-02
        String attJson = """
                {
                  "employeeId": 501,
                  "attendanceDate": "2026-11-02",
                  "status": "PRESENT",
                  "comment": "On time"
                }
                """;

        mockMvc.perform(post("/api/attendance/mark")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(attJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PRESENT"));

        // Duplicate attendance for same date should return 409 Conflict
        mockMvc.perform(post("/api/attendance/mark")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(attJson))
                .andExpect(status().isConflict());

        // Employee 502 cannot view Employee 501 profile
        mockMvc.perform(get("/api/employees/501")
                        .with(httpBasic("emp502", "emp123")))
                .andExpect(status().isForbidden());

        // Employee 501 can view their own monthly summary
        mockMvc.perform(get("/api/attendance/employee/501/summary")
                        .param("month", "2026-11")
                        .with(httpBasic("emp501", "emp123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(501))
                .andExpect(jsonPath("$.presentDays").value(1.0));
    }
}
