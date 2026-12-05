const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

let activeCredentials = {
  role: 'HR',
  username: 'hr',
  password: 'hr123',
  employeeId: 101,
};

export function setAuthSession(session) {
  activeCredentials = { ...activeCredentials, ...session };
}

export function getAuthSession() {
  return activeCredentials;
}

function authHeader() {
  const token = btoa(`${activeCredentials.username}:${activeCredentials.password}`);
  return { Authorization: `Basic ${token}` };
}

async function request(url, options = {}) {
  let response;
  try {
    response = await fetch(`${API_BASE}${url}`, {
      ...options,
      headers: {
        ...authHeader(),
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers,
      },
    });
  } catch {
    throw new Error('Cannot reach API Gateway on port 8080. Ensure Eureka, Employee Service, Payroll Service, and Gateway are running.');
  }

  const text = await response.text();
  if (!response.ok) {
    let message = text || `Request failed (${response.status})`;
    try {
      const parsed = JSON.parse(text);
      if (parsed.message) message = parsed.message;
      if (parsed.validationErrors) {
        const details = Object.entries(parsed.validationErrors).map(([k, v]) => `${k}: ${v}`).join('; ');
        if (details) message = `${message} (${details})`;
      }
    } catch {
      // plain text body
    }
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

export const api = {
  employees: () => request('/api/employees'),
  employeeById: (id) => request(`/api/employees/${encodeURIComponent(id)}`),
  createEmployee: (employee) => request('/api/employees', {
    method: 'POST',
    body: JSON.stringify(employee),
  }),
  deleteEmployee: (id) => request(`/api/employees/${encodeURIComponent(id)}`, {
    method: 'DELETE',
  }),
  attendance: () => request('/api/attendance'),
  attendanceByEmployee: (empId) => request(`/api/attendance/employee/${encodeURIComponent(empId)}`),
  markAttendance: (payload) => request('/api/attendance/mark', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  checkIn: (payload) => request('/api/attendance/check-in', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  checkOut: (payload) => request('/api/attendance/check-out', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),

  salaryStructures: () => request('/api/payroll/salary-structures'),
  saveSalaryStructure: (payload) => request('/api/payroll/salary-structures', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  updateSalaryStructure: (empId, payload) => request(`/api/payroll/salary-structures/employee/${encodeURIComponent(empId)}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  }),
  deleteSalaryStructure: (empId) => request(`/api/payroll/salary-structures/employee/${encodeURIComponent(empId)}`, {
    method: 'DELETE',
  }),

  payrolls: () => request('/api/payroll'),
  payrollsByEmployee: (empId) => request(`/api/payroll/employee/${encodeURIComponent(empId)}`),
  pendingPayrolls: () => request('/api/payroll/pending'),
  generatePayroll: (payload) => request('/api/payroll/generate', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  generateBulkPayroll: (month) => request(`/api/payroll/generate-bulk?month=${encodeURIComponent(month)}`, {
    method: 'POST',
  }),
  approvePayroll: (payrollId) => request(`/api/payroll/${encodeURIComponent(payrollId)}/approve`, {
    method: 'PUT',
  }),
  payPayroll: (payrollId) => request(`/api/payroll/${encodeURIComponent(payrollId)}/pay`, {
    method: 'PUT',
  }),

  monthlyReport: (month) => request(`/api/payroll/reports/monthly?month=${encodeURIComponent(month)}`),
  departmentReport: (month) => request(`/api/payroll/reports/department?month=${encodeURIComponent(month)}`),
  pendingReport: () => request('/api/payroll/reports/pending'),

  downloadPayslip: async (payrollId, filename) => {
    const response = await fetch(`${API_BASE}/api/payroll/${encodeURIComponent(payrollId)}/payslip`, {
      headers: authHeader(),
    });
    if (!response.ok) {
      const errText = await response.text();
      throw new Error(errText || `Failed to download payslip (${response.status})`);
    }
    const blob = await response.blob();
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename || `Payslip_${payrollId}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};
