-- ============================================================================
-- HRMS Employee & Attendance Microservice Database Schema & Seed Data
-- Database: abeshclhrms
-- ============================================================================

CREATE DATABASE IF NOT EXISTS abeshclhrms
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE abeshclhrms;

CREATE TABLE IF NOT EXISTS employee (
    id INT NOT NULL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    dept VARCHAR(100) NOT NULL,
    prog_stack VARCHAR(200),
    designation VARCHAR(100) DEFAULT 'Employee',
    email VARCHAR(150) UNIQUE,
    joining_date DATE,
    employment_status VARCHAR(30) DEFAULT 'ACTIVE',
    base_monthly_salary DECIMAL(12, 2),
    bank_account_number VARCHAR(40),
    pan_number VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS attendance (
    attendanceid BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    empid INT NOT NULL,
    attendancedate DATE NOT NULL,
    in_time DATETIME NULL,
    out_time DATETIME NULL,
    status VARCHAR(25) DEFAULT 'PRESENT',
    work_hours DOUBLE NULL,
    comment VARCHAR(255) NULL,
    CONSTRAINT fk_attendance_employee FOREIGN KEY (empid) REFERENCES employee(id) ON DELETE CASCADE,
    CONSTRAINT uk_attendance_emp_date UNIQUE (empid, attendancedate)
) ENGINE=InnoDB;

INSERT INTO employee (id, name, dept, prog_stack, designation, email, joining_date, employment_status, base_monthly_salary)
VALUES
  (101, 'Rohan Verma', 'Engineering', 'Java 27, Spring Boot, Microservices', 'Senior Java Developer', 'rohan.verma@peopledesk.io', '2025-04-01', 'ACTIVE', 100000.00),
  (102, 'Ananya Singh', 'Human Resources', 'Talent Acquisition, HR Operations', 'HR Lead', 'ananya.singh@peopledesk.io', '2025-02-15', 'ACTIVE', 75000.00),
  (103, 'Vikram Patel', 'Finance', 'Payroll Accounting, Compliance', 'Payroll Specialist', 'vikram.patel@peopledesk.io', '2025-06-10', 'ACTIVE', 82000.00)
ON DUPLICATE KEY UPDATE name = VALUES(name);
