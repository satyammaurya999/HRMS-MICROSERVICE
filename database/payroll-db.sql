-- ============================================================================
-- HRMS Payroll Management Microservice Database Schema
-- Database: hrms_payroll_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS hrms_payroll_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE hrms_payroll_db;

CREATE TABLE IF NOT EXISTS salary_structures (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    employee_id INT NOT NULL UNIQUE,
    employee_name VARCHAR(120) NOT NULL,
    department VARCHAR(100),
    designation VARCHAR(100),
    basic_salary DECIMAL(12, 2) NOT NULL,
    hra DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    da DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    conveyance_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    medical_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    special_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    other_allowances DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    pf_deduction DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    professional_tax DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    other_deductions DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    gross_salary DECIMAL(12, 2) NOT NULL,
    total_deductions DECIMAL(12, 2) NOT NULL,
    net_salary DECIMAL(12, 2) NOT NULL,
    paid_leave_quota_per_month INT NOT NULL DEFAULT 2,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    effective_from DATE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_salary_structure_emp UNIQUE (employee_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payroll_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    employee_id INT NOT NULL,
    employee_name VARCHAR(120) NOT NULL,
    department VARCHAR(100) NOT NULL,
    designation VARCHAR(100),
    email VARCHAR(150),
    bank_account_number VARCHAR(40),
    pan_number VARCHAR(20),
    payroll_month VARCHAR(7) NOT NULL,
    total_working_days INT NOT NULL,
    present_days DOUBLE NOT NULL,
    paid_leave_days DOUBLE NOT NULL,
    unpaid_leave_days DOUBLE NOT NULL,
    payable_days DOUBLE NOT NULL,
    structured_gross_salary DECIMAL(12, 2) NOT NULL,
    basic_salary DECIMAL(12, 2) NOT NULL,
    hra DECIMAL(12, 2) NOT NULL,
    da DECIMAL(12, 2) NOT NULL,
    conveyance_allowance DECIMAL(12, 2) NOT NULL,
    medical_allowance DECIMAL(12, 2) NOT NULL,
    special_allowance DECIMAL(12, 2) NOT NULL,
    other_allowances DECIMAL(12, 2) NOT NULL,
    total_allowances DECIMAL(12, 2) NOT NULL,
    gross_salary DECIMAL(12, 2) NOT NULL,
    lop_deduction DECIMAL(12, 2) NOT NULL,
    pf_deduction DECIMAL(12, 2) NOT NULL,
    professional_tax DECIMAL(12, 2) NOT NULL,
    other_deductions DECIMAL(12, 2) NOT NULL,
    total_deductions DECIMAL(12, 2) NOT NULL,
    net_salary DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    payment_date DATE NULL,
    payment_reference VARCHAR(100) NULL,
    generated_by VARCHAR(80),
    approved_by VARCHAR(80),
    approved_at DATETIME NULL,
    paid_by VARCHAR(80),
    remarks VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_payroll_emp_month UNIQUE (employee_id, payroll_month),
    INDEX idx_payroll_month (payroll_month),
    INDEX idx_payroll_status (status),
    INDEX idx_payroll_department (department)
) ENGINE=InnoDB;
