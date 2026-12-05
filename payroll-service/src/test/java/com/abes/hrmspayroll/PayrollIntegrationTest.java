package com.abes.hrmspayroll;

import com.abes.hrmspayroll.client.EmployeeAttendanceClient;
import com.abes.hrmspayroll.dto.ExternalAttendanceSummaryDTO;
import com.abes.hrmspayroll.dto.ExternalEmployeeDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hrms_payroll_int;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "eureka.client.enabled=false"
})
class PayrollIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private EmployeeAttendanceClient employeeAttendanceClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        ExternalEmployeeDTO emp = new ExternalEmployeeDTO();
        emp.setId(101);
        emp.setName("Rohan Verma");
        emp.setDept("Engineering");
        emp.setDesignation("Senior Java Developer");
        emp.setEmail("rohan@peopledesk.io");
        emp.setEmploymentStatus("ACTIVE");

        ExternalAttendanceSummaryDTO att = new ExternalAttendanceSummaryDTO();
        att.setEmployeeId(101);
        att.setEmployeeName("Rohan Verma");
        att.setDepartment("Engineering");
        att.setPayrollMonth("2026-11");
        att.setTotalWorkingDays(22);
        att.setPresentDays(21.0);
        att.setPaidLeaveDays(1);
        att.setUnpaidLeaveDays(0);
        att.setAttendanceRecordsMissing(false);

        when(employeeAttendanceClient.getEmployeeById(101)).thenReturn(emp);
        when(employeeAttendanceClient.getMonthlyAttendanceSummary(101, "2026-11")).thenReturn(att);
    }

    @Test
    void shouldExecuteFullPayrollWorkflowAndEnforceRbac() throws Exception {
        String structureJson = """
                {
                  "employeeId": 101,
                  "basicSalary": 60000.00,
                  "hra": 24000.00,
                  "da": 6000.00,
                  "conveyanceAllowance": 2000.00,
                  "medicalAllowance": 1500.00,
                  "specialAllowance": 6500.00,
                  "otherAllowances": 0.00,
                  "pfDeduction": 7200.00,
                  "professionalTax": 200.00,
                  "otherDeductions": 0.00,
                  "paidLeaveQuotaPerMonth": 2
                }
                """;

        mockMvc.perform(post("/api/payroll/salary-structures")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(structureJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grossSalary").value(100000.00))
                .andExpect(jsonPath("$.netSalary").value(92600.00));

        String generateJson = """
                {
                  "employeeId": 101,
                  "payrollMonth": "2026-11"
                }
                """;

        mockMvc.perform(post("/api/payroll/generate")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(generateJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("GENERATED"))
                .andExpect(jsonPath("$.netSalary").value(92600.00));

        // Duplicate generation for same employee & month returns 409 Conflict
        mockMvc.perform(post("/api/payroll/generate")
                        .with(httpBasic("hr", "hr123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(generateJson))
                .andExpect(status().isConflict());

        // Approve & Mark as Paid
        mockMvc.perform(put("/api/payroll/1/approve").with(httpBasic("hr", "hr123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(put("/api/payroll/1/pay").with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        // Another employee (emp102) is blocked from viewing emp101 payroll or payslip
        mockMvc.perform(get("/api/payroll/employee/101").with(httpBasic("emp102", "emp123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/payroll/1/payslip").with(httpBasic("emp102", "emp123")))
                .andExpect(status().isForbidden());

        // Employee 101 can download their own PDF payslip
        byte[] pdf = mockMvc.perform(get("/api/payroll/1/payslip").with(httpBasic("emp101", "emp123")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();

        assertTrue(pdf.length > 500);
        assertTrue(new String(pdf, 0, 5).startsWith("%PDF-"));
    }
}
