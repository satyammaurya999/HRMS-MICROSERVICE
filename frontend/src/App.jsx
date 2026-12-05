import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { api, getAuthSession, setAuthSession } from './api.js';

const today = () => {
  const date = new Date();
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 10);
};

const currentMonth = () => today().slice(0, 7);

function buildLocalDateTime(dateStr) {
  const now = new Date();
  const pad = (value) => String(value).padStart(2, '0');
  return `${dateStr}T${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

function initials(name) {
  return String(name ?? '').trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() || '—';
}

function currency(val) {
  const n = Number(val ?? 0);
  return '₹' + n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function formatDate(value) {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat('en', {
    month: 'short', day: 'numeric', year: 'numeric',
  }).format(date);
}

function formatTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat('en', {
    hour: 'numeric', minute: '2-digit',
  }).format(date);
}

function LoadingSpinner({ className = '' }) {
  return <span className={`loading-spinner ${className}`} aria-hidden="true" />;
}

function upsertEmployee(records, employee) {
  if (!employee || employee.id == null) return records;
  const index = records.findIndex((record) => record.id === employee.id);
  if (index === -1) return [...records, employee];
  return records.map((record, recordIndex) => recordIndex === index ? employee : record);
}

function upsertAttendance(records, attendance) {
  if (!attendance) return records;
  const index = records.findIndex((record) => (
    (attendance.attendanceId != null && record.attendanceId === attendance.attendanceId)
    || (record.employeeId === attendance.employeeId && record.attendanceDate === attendance.attendanceDate)
  ));
  if (index === -1) return [attendance, ...records];
  return records.map((record, recordIndex) => recordIndex === index ? attendance : record);
}

function App() {
  const [role, setRole] = useState('HR');
  const [empLoginId, setEmpLoginId] = useState('101');
  const [page, setPage] = useState('Overview');
  const [employees, setEmployees] = useState([]);
  const [attendance, setAttendance] = useState([]);
  const [structures, setStructures] = useState([]);
  const [payrolls, setPayrolls] = useState([]);
  const [reportMonth, setReportMonth] = useState(currentMonth());
  const [monthlyReport, setMonthlyReport] = useState(null);
  const [deptReport, setDeptReport] = useState(null);

  const [isLoadingEmployees, setIsLoadingEmployees] = useState(true);
  const [isLoadingAttendance, setIsLoadingAttendance] = useState(true);
  const [isLoadingPayroll, setIsLoadingPayroll] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [query, setQuery] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);
  const [savingAction, setSavingAction] = useState('');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [employeeLookupError, setEmployeeLookupError] = useState(null);
  const loadCounters = useRef({ employees: 0, attendance: 0, payroll: 0 });
  const employeeLookupTimer = useRef(null);
  const employeeLookupInFlight = useRef(null);

  const [form, setForm] = useState({
    id: '', name: '', dept: '', designation: 'Software Engineer', email: '', progStack: '', baseMonthlySalary: '',
  });

  const [selectedEmployee, setSelectedEmployee] = useState('');
  const [attDate, setAttDate] = useState(today());
  const [attStatus, setAttStatus] = useState('PRESENT');

  const [salForm, setSalForm] = useState({
    employeeId: '',
    basicSalary: '50000',
    hra: '20000',
    da: '5000',
    conveyanceAllowance: '2000',
    medicalAllowance: '1500',
    specialAllowance: '6500',
    otherAllowances: '0',
    pfDeduction: '6000',
    professionalTax: '200',
    otherDeductions: '0',
    paidLeaveQuotaPerMonth: '2',
  });

  const [payGenForm, setPayGenForm] = useState({
    employeeId: '',
    payrollMonth: currentMonth(),
    remarks: '',
  });

  const handleRoleSwitch = (newRole, customEmpId = empLoginId) => {
    setRole(newRole);
    if (newRole !== 'EMPLOYEE') {
      setEmployeeLookupError(null);
    }
    if (newRole === 'ADMIN') {
      setAuthSession({ role: 'ADMIN', username: 'admin', password: 'admin123' });
    } else if (newRole === 'HR') {
      setAuthSession({ role: 'HR', username: 'hr', password: 'hr123' });
    } else {
      const id = String(customEmpId ?? '').trim();
      setAuthSession({
        role: 'EMPLOYEE',
        username: `emp${id || '101'}`,
        password: 'emp123',
        employeeId: id ? Number(id) : null,
      });
    }
  };

  const loadData = useCallback(async () => {
    setError('');
    loadCounters.current.employees += 1;
    loadCounters.current.attendance += 1;
    loadCounters.current.payroll += 1;
    setIsLoadingEmployees(true);
    setIsLoadingAttendance(true);
    setIsLoadingPayroll(true);
    try {
      const session = getAuthSession();
      if (session.role === 'EMPLOYEE') {
        const [employeeResult, attendanceResult, payrollResult] = await Promise.allSettled([
          api.employeeById(session.employeeId),
          api.attendanceByEmployee(session.employeeId),
          api.payrollsByEmployee(session.employeeId),
        ]);
        const currentSession = getAuthSession();
        if (currentSession.role !== 'EMPLOYEE'
            || Number(currentSession.employeeId) !== Number(session.employeeId)) {
          return;
        }

        const notFoundResult = [employeeResult, attendanceResult].find((result) => (
          result.status === 'rejected' && result.reason?.status === 404
        ));
        if (notFoundResult || (employeeResult.status === 'fulfilled' && !employeeResult.value)) {
          setEmployees([]);
          setAttendance([]);
          setPayrolls([]);
          setStructures([]);
          setEmployeeLookupError({
            id: String(session.employeeId),
            message: notFoundResult?.reason?.message || `Employee not found with ID ${session.employeeId}`,
          });
          return;
        }
        if (employeeResult.status === 'rejected') throw employeeResult.reason;
        if (attendanceResult.status === 'rejected') throw attendanceResult.reason;

        setEmployeeLookupError(null);
        setEmployees([employeeResult.value]);
        setAttendance(Array.isArray(attendanceResult.value) ? attendanceResult.value : []);
        setPayrolls(payrollResult.status === 'fulfilled' && Array.isArray(payrollResult.value)
          ? payrollResult.value
          : []);
        setStructures([]);
      } else {
        const [empData, attData, structData, payData] = await Promise.all([
          api.employees(),
          api.attendance(),
          api.salaryStructures().catch(() => []),
          api.payrolls().catch(() => []),
        ]);
        setEmployees(Array.isArray(empData) ? empData : []);
        setAttendance(Array.isArray(attData) ? attData : []);
        setStructures(Array.isArray(structData) ? structData : []);
        setPayrolls(Array.isArray(payData) ? payData : []);
        setEmployeeLookupError(null);
      }
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      loadCounters.current.employees -= 1;
      loadCounters.current.attendance -= 1;
      loadCounters.current.payroll -= 1;
      setIsLoadingEmployees(loadCounters.current.employees > 0);
      setIsLoadingAttendance(loadCounters.current.attendance > 0);
      setIsLoadingPayroll(loadCounters.current.payroll > 0);
    }
  }, []);

  function triggerEmployeeLookup(employeeId = empLoginId) {
    const id = String(employeeId).trim();
    if (!id) {
      setEmployeeLookupError(null);
      setEmployees([]);
      setAttendance([]);
      setPayrolls([]);
      setStructures([]);
      return;
    }
    if (employeeLookupInFlight.current === id) return;

    handleRoleSwitch('EMPLOYEE', id);
    employeeLookupInFlight.current = id;
    void loadData().finally(() => {
      if (employeeLookupInFlight.current === id) {
        employeeLookupInFlight.current = null;
      }
    });
  }

  const loadReports = useCallback(async (month) => {
    if (role === 'EMPLOYEE') return;
    try {
      const [mRep, dRep] = await Promise.all([
        api.monthlyReport(month),
        api.departmentReport(month),
      ]);
      setMonthlyReport(mRep);
      setDeptReport(dRep);
    } catch (e) {
      setError(e.message);
    }
  }, [role]);

  useEffect(() => {
    if (employeeLookupTimer.current) {
      clearTimeout(employeeLookupTimer.current);
      employeeLookupTimer.current = null;
    }
    if (role !== 'EMPLOYEE') {
      void loadData();
      return undefined;
    }

    const id = empLoginId.trim();
    if (!id) {
      setEmployeeLookupError(null);
      setEmployees([]);
      setAttendance([]);
      setPayrolls([]);
      setStructures([]);
      setIsLoadingEmployees(false);
      setIsLoadingAttendance(false);
      setIsLoadingPayroll(false);
      return undefined;
    }

    employeeLookupTimer.current = setTimeout(() => {
      employeeLookupTimer.current = null;
      triggerEmployeeLookup(id);
    }, 500);
    return () => {
      if (employeeLookupTimer.current) {
        clearTimeout(employeeLookupTimer.current);
        employeeLookupTimer.current = null;
      }
    };
  }, [loadData, role, empLoginId]);

  useEffect(() => {
    if (page === 'Payroll Reports') {
      void loadReports(reportMonth);
    }
  }, [page, reportMonth, loadReports]);

  useEffect(() => {
    if (role === 'EMPLOYEE') {
      setSelectedEmployee(String(empLoginId));
    } else if (!selectedEmployee && employees.length > 0) {
      setSelectedEmployee(String(employees[0].id));
    }
  }, [role, empLoginId, employees, selectedEmployee]);

  const todayAttendance = useMemo(
    () => attendance.filter((r) => r.attendanceDate === today()),
    [attendance],
  );

  const filteredEmployees = useMemo(() => {
    const term = query.trim().toLowerCase();
    if (!term) return employees;
    return employees.filter((e) =>
      [e.name, e.dept, e.designation, e.email, e.id].some((v) => String(v ?? '').toLowerCase().includes(term)),
    );
  }, [employees, query]);

  const previewTotals = useMemo(() => {
    const gross = ['basicSalary', 'hra', 'da', 'conveyanceAllowance', 'medicalAllowance', 'specialAllowance', 'otherAllowances']
      .reduce((acc, k) => acc + (Number(salForm[k]) || 0), 0);
    const deductions = ['pfDeduction', 'professionalTax', 'otherDeductions']
      .reduce((acc, k) => acc + (Number(salForm[k]) || 0), 0);
    return { gross, deductions, net: Math.max(0, gross - deductions) };
  }, [salForm]);

  async function saveEmployee(event) {
    event.preventDefault();
    setSaving(true);
    setSavingAction('employee');
    setError('');
    setNotice('');
    try {
      const createdEmployee = await api.createEmployee({
        id: form.id ? Number(form.id) : null,
        name: form.name.trim(),
        dept: form.dept.trim(),
        designation: form.designation.trim(),
        email: form.email.trim() || null,
        progStack: form.progStack.trim(),
        baseMonthlySalary: form.baseMonthlySalary ? Number(form.baseMonthlySalary) : null,
      });
      setEmployees((current) => upsertEmployee(current, createdEmployee));
      setShowForm(false);
      setForm({ id: '', name: '', dept: '', designation: 'Software Engineer', email: '', progStack: '', baseMonthlySalary: '' });
      setNotice('Employee registered successfully.');
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
      setSavingAction('');
    }
  }

  async function removeEmployee(employee) {
    if (!window.confirm(`Remove ${employee.name} (#${employee.id})?`)) return;
    setError('');
    setNotice('');
    try {
      await api.deleteEmployee(employee.id);
      setNotice('Employee removed successfully.');
      await loadData();
    } catch (err) {
      setError(err.message);
    }
  }

  async function markAttendance(event) {
    event.preventDefault();
    if (!selectedEmployee) {
      setError('Please select an employee first.');
      setNotice('');
      return;
    }
    setSaving(true);
    setSavingAction('attendance');
    setError('');
    setNotice('');
    try {
      const savedAttendance = await api.markAttendance({
        employeeId: Number(selectedEmployee),
        attendanceDate: attDate,
        status: attStatus,
        inTime: (attStatus === 'PRESENT' || attStatus === 'HALF_DAY') ? buildLocalDateTime(attDate) : null,
        outTime: null,
        comment: 'Marked ' + attStatus + ' via PeopleDesk',
      });
      setAttendance((current) => upsertAttendance(current, savedAttendance));
      setNotice('Attendance recorded successfully.');
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
      setSavingAction('');
    }
  }

  async function handleCheckIn() {
    if (!selectedEmployee || !attDate) return;
    setSaving(true);
    setSavingAction('check-in');
    setError('');
    setNotice('');
    try {
      const savedAttendance = await api.checkIn({
        employeeId: Number(selectedEmployee),
        date: attDate,
        checkInTime: buildLocalDateTime(attDate),
        comment: 'Checked in from PeopleDesk',
      });
      setAttendance((current) => upsertAttendance(current, savedAttendance));
      setNotice(`Checked in Employee #${selectedEmployee} successfully.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
      setSavingAction('');
    }
  }

  async function handleCheckOut() {
    if (!selectedEmployee || !attDate) return;
    setSaving(true);
    setSavingAction('check-out');
    setError('');
    setNotice('');
    try {
      const savedAttendance = await api.checkOut({
        employeeId: Number(selectedEmployee),
        date: attDate,
        checkOutTime: buildLocalDateTime(attDate),
        comment: 'Checked out from PeopleDesk',
      });
      setAttendance((current) => upsertAttendance(current, savedAttendance));
      setNotice(`Checked out Employee #${selectedEmployee} successfully.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
      setSavingAction('');
    }
  }

  async function handleSaveSalaryStructure(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    setNotice('');
    try {
      const payload = {
        employeeId: Number(salForm.employeeId),
        basicSalary: Number(salForm.basicSalary),
        hra: Number(salForm.hra),
        da: Number(salForm.da),
        conveyanceAllowance: Number(salForm.conveyanceAllowance),
        medicalAllowance: Number(salForm.medicalAllowance),
        specialAllowance: Number(salForm.specialAllowance),
        otherAllowances: Number(salForm.otherAllowances),
        pfDeduction: Number(salForm.pfDeduction),
        professionalTax: Number(salForm.professionalTax),
        otherDeductions: Number(salForm.otherDeductions),
        paidLeaveQuotaPerMonth: Number(salForm.paidLeaveQuotaPerMonth),
      };
      const existing = structures.find((s) => s.employeeId === payload.employeeId);
      if (existing) {
        await api.updateSalaryStructure(payload.employeeId, payload);
        setNotice(`Salary structure updated for Employee #${payload.employeeId}.`);
      } else {
        await api.saveSalaryStructure(payload);
        setNotice(`Salary structure created for Employee #${payload.employeeId}.`);
      }
      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleGenerateSinglePayroll(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    setNotice('');
    try {
      await api.generatePayroll({
        employeeId: Number(payGenForm.employeeId),
        payrollMonth: payGenForm.payrollMonth,
        remarks: payGenForm.remarks,
      });
      setNotice(`Payroll generated for Employee #${payGenForm.employeeId} (${payGenForm.payrollMonth}).`);
      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleBulkPayroll() {
    setSaving(true);
    setError('');
    setNotice('');
    try {
      const res = await api.generateBulkPayroll(payGenForm.payrollMonth);
      setNotice(`Batch run for ${res.payrollMonth}: ${res.generatedCount} generated, ${res.skippedExistingCount} skipped, ${res.failedCount} failed.`);
      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleApprove(id) {
    setError('');
    try {
      await api.approvePayroll(id);
      setNotice(`Payroll #${id} approved.`);
      await loadData();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handlePay(id) {
    setError('');
    try {
      await api.payPayroll(id);
      setNotice(`Payroll #${id} marked as PAID.`);
      await loadData();
    } catch (err) {
      setError(err.message);
    }
  }

  const navItems = role === 'EMPLOYEE'
    ? [
        { name: 'Overview', icon: '◫' },
        { name: 'Attendance', icon: '◷' },
        { name: 'Payroll History', icon: '₹' },
      ]
    : [
        { name: 'Overview', icon: '◫' },
        { name: 'Employees', icon: '♙' },
        { name: 'Attendance', icon: '◷' },
        { name: 'Salary Structure', icon: '◈' },
        { name: 'Generate Payroll', icon: '⚙' },
        { name: 'Payroll History', icon: '₹' },
        { name: 'Payroll Reports', icon: '▤' },
      ];

  return (
    <div className="app-shell">
      {mobileMenuOpen && (
        <button
          className="mobile-drawer-backdrop"
          type="button"
          aria-label="Close navigation menu"
          onClick={() => setMobileMenuOpen(false)}
        />
      )}
      <aside className={`sidebar ${mobileMenuOpen ? 'mobile-open' : ''}`} id="main-navigation-drawer">
        <button className="brand" type="button" onClick={() => {
          setPage('Overview');
          setMobileMenuOpen(false);
        }}>
          <span className="brand-mark">p</span>
          <span>people<span className="brand-light">desk</span><small>HRMS & PAYROLL SUITE</small></span>
        </button>
        <div className="nav-caption">WORKSPACE</div>
        <nav aria-label="Main navigation">
          {navItems.map((item) => (
            <button
              key={item.name}
              className={`nav-link ${page === item.name ? 'active' : ''}`}
              onClick={() => {
                setPage(item.name);
                setMobileMenuOpen(false);
              }}
            >
              <span className="nav-icon" aria-hidden="true">{item.icon}</span>{item.name}
              {item.name === 'Employees' && <span className="nav-count">{employees.length}</span>}
              {item.name === 'Payroll History' && <span className="nav-count">{payrolls.length}</span>}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="role-switcher">
            <label htmlFor="role-select">ACTIVE RBAC ROLE</label>
            <select
              id="role-select"
              value={role}
              onChange={(e) => {
                const next = e.target.value;
                handleRoleSwitch(next);
                setPage('Overview');
              }}
            >
              <option value="ADMIN">ADMIN (Full Access)</option>
              <option value="HR">HR (Manage & Approve)</option>
              <option value="EMPLOYEE">EMPLOYEE (Self-Service)</option>
            </select>
            {role === 'EMPLOYEE' && (
              <input
                type="number"
                min="1"
                value={empLoginId}
                onChange={(e) => {
                  const value = e.target.value;
                  setEmpLoginId(value);
                  handleRoleSwitch('EMPLOYEE', value);
                  setEmployees([]);
                  setAttendance([]);
                  setPayrolls([]);
                  setStructures([]);
                  setIsLoadingEmployees(Boolean(value.trim()));
                  setIsLoadingAttendance(Boolean(value.trim()));
                  setIsLoadingPayroll(Boolean(value.trim()));
                  if (!value.trim()) setEmployeeLookupError(null);
                }}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    if (employeeLookupTimer.current) {
                      clearTimeout(employeeLookupTimer.current);
                      employeeLookupTimer.current = null;
                    }
                    triggerEmployeeLookup(e.currentTarget.value);
                  }
                }}
                onBlur={(e) => {
                  if (employeeLookupTimer.current) {
                    clearTimeout(employeeLookupTimer.current);
                    employeeLookupTimer.current = null;
                  }
                  triggerEmployeeLookup(e.currentTarget.value);
                }}
                placeholder="Employee ID (e.g. 101)"
              />
            )}
          </div>
          <div className="profile">
            <div className="profile-avatar">{role.slice(0, 2)}</div>
            <div>
              <strong>{role === 'EMPLOYEE' ? `Employee #${empLoginId}` : `${role} Portal`}</strong>
            </div>
          </div>
        </div>
      </aside>

      <main className="main-area" id="overview">
        <header className="topbar">
          <div className="topbar-left">
            <button
              className="mobile-menu-button"
              type="button"
              aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              aria-expanded={mobileMenuOpen}
              aria-controls="main-navigation-drawer"
              onClick={() => setMobileMenuOpen((open) => !open)}
            >
              ☰
            </button>
            <div className="breadcrumb">Workspace <span>/</span> <strong>{page}</strong></div>
          </div>
          <div className="topbar-right">
            <span className="today-pill"><span className="live-dot" /> Microservices Connected</span>
            <label className="sr-only" htmlFor="mobile-role-select">ACTIVE RBAC ROLE</label>
            <select
              id="mobile-role-select"
              className="mobile-role-select"
              aria-label="ACTIVE RBAC ROLE"
              value={role}
              onChange={(e) => {
                handleRoleSwitch(e.target.value);
                setPage('Overview');
              }}
            >
              <option value="ADMIN">ADMIN</option>
              <option value="HR">HR</option>
              <option value="EMPLOYEE">EMPLOYEE</option>
            </select>
            <div className="top-avatar">{role.slice(0, 2)}</div>
          </div>
        </header>

        <div className="content-wrap">
          {employeeLookupError && (
            <div className="employee-not-found-alert" role="alert">
              <span>
                Employee not found with ID 😟{employeeLookupError.id} please add an employee record.
                {employeeLookupError.message !== `Employee not found with ID ${employeeLookupError.id}`
                  && <small>{employeeLookupError.message}</small>}
              </span>
              <button
                type="button"
                aria-label="Dismiss employee not found alert"
                onClick={() => setEmployeeLookupError(null)}
              >
                ×
              </button>
            </div>
          )}
          {(error || notice) && (
            <div className={`alert ${error ? 'alert-error' : 'alert-success'}`} role="status">
              {error || notice}
              <button onClick={() => { setError(''); setNotice(''); }} aria-label="Dismiss">×</button>
            </div>
          )}

          {page === 'Overview' && (
            <>
              <section className="welcome-row">
                <div>
                  <div className="eyebrow">PEOPLE & PAYROLL OPERATIONS</div>
                  <h1><span>A good day starts with</span> <span className="title-muted">your people.</span></h1>
                  <p className="page-subtitle">Unified Employee Directory, Attendance Tracking, and Automated Payroll Processing.</p>
                </div>
                {role !== 'EMPLOYEE' && (
                  <button className="button button-primary" onClick={() => { setPage('Employees'); setShowForm(true); }}>
                    <span>＋</span> Add employee
                  </button>
                )}
              </section>

              <section className="stats-grid">
                {role === 'EMPLOYEE' ? (
                  <article className="stat-card employee-profile-card">
                    <div className="employee-profile-header">
                      <span>EMPLOYEE PROFILE</span>
                      <span className="employee-id-pill">ID #{employees[0]?.id ?? empLoginId}</span>
                    </div>
                    {isLoadingEmployees ? (
                      <div className="employee-profile-state" role="status">
                        <LoadingSpinner className="employee-profile-spinner" />
                        <span>Fetching profile...</span>
                      </div>
                    ) : employees[0] ? (
                      <>
                        <div className="employee-identity">
                          <div className="employee-profile-avatar">{initials(employees[0].name)}</div>
                          <div className="employee-identity-details">
                            <h2 className="employee-profile-name" title={employees[0].name}>
                              {employees[0].name || 'Unnamed employee'}
                            </h2>
                            <div className="employee-profile-tags">
                              <span>{employees[0].designation || 'Employee'}</span>
                              <span>{employees[0].dept || 'Department not set'}</span>
                            </div>
                          </div>
                        </div>
                        <div className="employee-profile-footer">
                          <svg viewBox="0 0 16 16" aria-hidden="true">
                            <path d="M2 4.5 8 9l6-4.5M3 3h10a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H3a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1Z" />
                          </svg>
                          <span title={employees[0].email || 'Active Self-Service Profile'}>
                            {employees[0].email || 'Active Self-Service Profile'}
                          </span>
                        </div>
                      </>
                    ) : (
                      <div className="employee-profile-state employee-profile-not-found" role="status">
                        <span className="employee-profile-alert-icon" aria-hidden="true">!</span>
                        <strong>No Profile Found</strong>
                        <span>Check Employee ID in sidebar</span>
                      </div>
                    )}
                  </article>
                ) : (
                  <article className="stat-card">
                    <div className="stat-top"><span>Total people</span><span className="stat-icon sage">♙</span></div>
                    <strong className="stat-value">
                      {isLoadingEmployees
                        ? <LoadingSpinner className="stat-spinner stat-spinner-dark" />
                        : employees.length}
                    </strong>
                    <span className="stat-foot">Registered in directory</span>
                  </article>
                )}
                <article className="stat-card">
                  <div className="stat-top"><span>Checked in today</span><span className="stat-icon mint">◷</span></div>
                  <strong className="stat-value">
                    {isLoadingAttendance
                      ? <LoadingSpinner className="stat-spinner stat-spinner-light" />
                      : todayAttendance.length}
                  </strong>
                  <span className="stat-foot">{formatDate(today())}</span>
                </article>
                <article className="stat-card">
                  <div className="stat-top"><span>Payroll records</span><span className="stat-icon sand">₹</span></div>
                  <strong className="stat-value">
                    {isLoadingPayroll
                      ? <LoadingSpinner className="stat-spinner stat-spinner-light" />
                      : payrolls.length}
                  </strong>
                  <span className="stat-foot">{payrolls.filter((p) => p.status === 'PAID').length} disbursed</span>
                </article>
              </section>

              <section className="panel activity-panel">
                <div className="panel-heading">
                  <div><div className="eyebrow">RECENT PAYSLIPS</div><h2>Latest Payroll Runs</h2></div>
                  <button className="text-button" onClick={() => setPage('Payroll History')}>View all <span>→</span></button>
                </div>
                <PayrollTable records={[...payrolls].slice(0, 5)} role={role} onApprove={handleApprove} onPay={handlePay} />
              </section>
            </>
          )}

          {page === 'Employees' && role !== 'EMPLOYEE' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">PEOPLE DIRECTORY</div><h1><span>Meet your</span> <span className="title-muted">people.</span></h1></div>
                <button className="button button-primary" onClick={() => setShowForm(true)}><span>＋</span> Add employee</button>
              </section>
              <section className="panel directory-panel">
                <div className="directory-toolbar">
                  <div><h2>All employees <span className="count-badge">{employees.length}</span></h2></div>
                  <label className="search-box">
                    <span>⌕</span>
                    <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search people…" />
                  </label>
                </div>
                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr><th>EMPLOYEE</th><th>ID</th><th>DEPARTMENT</th><th>DESIGNATION</th><th>EMAIL</th><th>STATUS</th><th></th></tr>
                    </thead>
                    <tbody>
                      {filteredEmployees.map((emp, idx) => (
                        <tr key={emp.id}>
                          <td><div className="table-person"><div className={`person-avatar avatar-${idx % 5}`}>{initials(emp.name)}</div><strong>{emp.name || 'Unnamed employee'}</strong></div></td>
                          <td>#{emp.id}</td>
                          <td>{emp.dept}</td>
                          <td>{emp.designation || 'Employee'}</td>
                          <td>{emp.email || '—'}</td>
                          <td><span className="badge badge-PAID">{emp.employmentStatus || 'ACTIVE'}</span></td>
                          <td className="action-cell">
                            {role === 'ADMIN' && <button className="delete-button" onClick={() => removeEmployee(emp)} title="Delete">×</button>}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            </>
          )}

          {page === 'Attendance' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">TIME & PRESENCE</div><h1><span>Attendance</span> <span className="title-muted">Management</span></h1></div>
              </section>
              <section className="attendance-page-grid">
                <article className="panel checkin-card">
                  <div className="eyebrow">RECORD ENTRY</div>
                  <h2>Mark Attendance</h2>
                  <form onSubmit={markAttendance} className="checkin-form">
                    <label>Employee</label>
                    <select value={selectedEmployee} onChange={(e) => setSelectedEmployee(e.target.value)} required>
                      <option value="">Choose employee</option>
                      {employees.map((e) => <option key={e.id} value={e.id}>{e.name} · #{e.id}</option>)}
                    </select>
                    <div className="two-col-form">
                      <div>
                        <label>Date</label>
                        <input type="date" value={attDate} onChange={(e) => setAttDate(e.target.value)} required />
                      </div>
                      <div>
                        <label>Status</label>
                        <select value={attStatus} onChange={(e) => setAttStatus(e.target.value)}>
                          <option value="PRESENT">PRESENT</option>
                          <option value="HALF_DAY">HALF_DAY</option>
                          <option value="PAID_LEAVE">PAID_LEAVE</option>
                          <option value="UNPAID_LEAVE">UNPAID_LEAVE</option>
                          <option value="ABSENT">ABSENT</option>
                        </select>
                      </div>
                    </div>
                    <div className="attendance-actions">
                      <button
                        type="button"
                        className="button button-primary"
                        disabled={saving || !selectedEmployee}
                        onClick={handleCheckIn}
                      >
                        {savingAction === 'check-in'
                          ? <span className="button-loading"><LoadingSpinner />Saving...</span>
                          : 'Check In'}
                      </button>
                      <button
                        type="button"
                        className="button button-quiet"
                        disabled={saving || !selectedEmployee}
                        onClick={handleCheckOut}
                      >
                        {savingAction === 'check-out'
                          ? <span className="button-loading"><LoadingSpinner />Saving...</span>
                          : 'Check Out'}
                      </button>
                      <button type="submit" className="button button-quiet" disabled={saving}>
                        {savingAction === 'attendance'
                          ? <span className="button-loading"><LoadingSpinner />Saving...</span>
                          : 'Mark Leave / Status'}
                      </button>
                    </div>
                  </form>
                </article>
                <article className="panel attendance-note">
                  <span className="note-icon">✳</span>
                  <h2>Payroll-Synced Presence</h2>
                  <p>Attendance statuses directly feed the Payroll Service’s working-day, paid-leave quota, and Loss-of-Pay calculations.</p>
                </article>
              </section>
              <section className="panel activity-panel">
                <div className="panel-heading"><div><h2>Attendance Log</h2></div><span className="count-badge">{attendance.length} records</span></div>
                <div className="table-scroll">
                  <table>
                    <thead><tr><th>EMPLOYEE</th><th>DATE</th><th>CHECK-IN</th><th>CHECK-OUT</th><th>WORK HOURS</th><th>STATUS</th></tr></thead>
                    <tbody>
                      {[...attendance].slice(0, 25).map((r, idx) => (
                        <tr key={r.attendanceId ?? idx}>
                          <td><strong>{r.employeeName || `Employee #${r.employeeId}`}</strong></td>
                          <td>{formatDate(r.attendanceDate)}</td>
                          <td>{formatTime(r.inTime)}</td>
                          <td>{formatTime(r.outTime)}</td>
                          <td>{r.workHours == null ? '—' : `${r.workHours} hrs`}</td>
                          <td><span className={`badge badge-${r.status || 'PRESENT'}`}>{r.status || 'PRESENT'}</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            </>
          )}

          {page === 'Salary Structure' && role !== 'EMPLOYEE' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">COMPENSATION SETUP</div><h1><span>Salary</span> <span className="title-muted">Structures</span></h1></div>
              </section>
              <section className="panel" style={{ marginBottom: 18 }}>
                <h2>Configure Employee Salary Structure</h2>
                <form onSubmit={handleSaveSalaryStructure} className="checkin-form">
                  <div className="three-col-form">
                    <div>
                      <label>Employee</label>
                      <select value={salForm.employeeId} onChange={(e) => setSalForm({ ...salForm, employeeId: e.target.value })} required>
                        <option value="">Select Employee</option>
                        {employees.map((e) => <option key={e.id} value={e.id}>{e.name} (#{e.id})</option>)}
                      </select>
                    </div>
                    <div>
                      <label>Basic Salary (₹)</label>
                      <input type="number" step="0.01" required value={salForm.basicSalary} onChange={(e) => setSalForm({ ...salForm, basicSalary: e.target.value })} />
                    </div>
                    <div>
                      <label>HRA (₹)</label>
                      <input type="number" step="0.01" value={salForm.hra} onChange={(e) => setSalForm({ ...salForm, hra: e.target.value })} />
                    </div>
                    <div>
                      <label>DA (₹)</label>
                      <input type="number" step="0.01" value={salForm.da} onChange={(e) => setSalForm({ ...salForm, da: e.target.value })} />
                    </div>
                    <div>
                      <label>Conveyance Allowance (₹)</label>
                      <input type="number" step="0.01" value={salForm.conveyanceAllowance} onChange={(e) => setSalForm({ ...salForm, conveyanceAllowance: e.target.value })} />
                    </div>
                    <div>
                      <label>Medical Allowance (₹)</label>
                      <input type="number" step="0.01" value={salForm.medicalAllowance} onChange={(e) => setSalForm({ ...salForm, medicalAllowance: e.target.value })} />
                    </div>
                    <div>
                      <label>Special Allowance (₹)</label>
                      <input type="number" step="0.01" value={salForm.specialAllowance} onChange={(e) => setSalForm({ ...salForm, specialAllowance: e.target.value })} />
                    </div>
                    <div>
                      <label>Other Allowances (₹)</label>
                      <input type="number" step="0.01" value={salForm.otherAllowances} onChange={(e) => setSalForm({ ...salForm, otherAllowances: e.target.value })} />
                    </div>
                    <div>
                      <label>Provident Fund / PF (₹)</label>
                      <input type="number" step="0.01" value={salForm.pfDeduction} onChange={(e) => setSalForm({ ...salForm, pfDeduction: e.target.value })} />
                    </div>
                    <div>
                      <label>Professional Tax (₹)</label>
                      <input type="number" step="0.01" value={salForm.professionalTax} onChange={(e) => setSalForm({ ...salForm, professionalTax: e.target.value })} />
                    </div>
                    <div>
                      <label>Other Deductions (₹)</label>
                      <input type="number" step="0.01" value={salForm.otherDeductions} onChange={(e) => setSalForm({ ...salForm, otherDeductions: e.target.value })} />
                    </div>
                    <div>
                      <label>Paid Leave Quota / Month</label>
                      <input type="number" min="0" max="31" value={salForm.paidLeaveQuotaPerMonth} onChange={(e) => setSalForm({ ...salForm, paidLeaveQuotaPerMonth: e.target.value })} />
                    </div>
                  </div>
                  <div className="summary-banner">
                    <span>Gross Salary: <strong>{currency(previewTotals.gross)}</strong></span>
                    <span>Total Deductions: <strong>{currency(previewTotals.deductions)}</strong></span>
                    <span>Estimated Net Pay: <strong>{currency(previewTotals.net)}</strong></span>
                  </div>
                  <button className="button button-primary" disabled={saving}>{saving ? 'Saving…' : 'Save Salary Structure'}</button>
                </form>
              </section>

              <section className="panel activity-panel">
                <div className="panel-heading"><h2>Configured Salary Structures</h2><span className="count-badge">{structures.length}</span></div>
                <div className="table-scroll">
                  <table>
                    <thead><tr><th>EMPLOYEE</th><th>DEPT</th><th>BASIC</th><th>GROSS</th><th>DEDUCTIONS</th><th>NET SALARY</th><th>PAID LEAVES</th></tr></thead>
                    <tbody>
                      {structures.map((s) => (
                        <tr key={s.id}>
                          <td><strong>{s.employeeName}</strong> (#{s.employeeId})</td>
                          <td>{s.department}</td>
                          <td>{currency(s.basicSalary)}</td>
                          <td>{currency(s.grossSalary)}</td>
                          <td>{currency(s.totalDeductions)}</td>
                          <td><strong>{currency(s.netSalary)}</strong></td>
                          <td>{s.paidLeaveQuotaPerMonth} days</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            </>
          )}

          {page === 'Generate Payroll' && role !== 'EMPLOYEE' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">MONTHLY RUN</div><h1><span>Generate &amp; Process</span> <span className="title-muted">Payroll</span></h1></div>
                <button className="button button-soft" onClick={handleBulkPayroll} disabled={saving}>
                  Run Bulk Payroll for {payGenForm.payrollMonth} <span>→</span>
                </button>
              </section>
              <section className="panel" style={{ marginBottom: 18 }}>
                <h2>Generate Single Employee Payroll</h2>
                <form onSubmit={handleGenerateSinglePayroll} className="three-col-form">
                  <div>
                    <label>Employee</label>
                    <select value={payGenForm.employeeId} onChange={(e) => setPayGenForm({ ...payGenForm, employeeId: e.target.value })} required>
                      <option value="">Select Employee</option>
                      {employees.map((e) => <option key={e.id} value={e.id}>{e.name} (#{e.id})</option>)}
                    </select>
                  </div>
                  <div>
                    <label>Payroll Month (YYYY-MM)</label>
                    <input type="month" value={payGenForm.payrollMonth} onChange={(e) => setPayGenForm({ ...payGenForm, payrollMonth: e.target.value })} required />
                  </div>
                  <div>
                    <label>Remarks</label>
                    <input value={payGenForm.remarks} onChange={(e) => setPayGenForm({ ...payGenForm, remarks: e.target.value })} placeholder="Optional payroll note" />
                  </div>
                  <div>
                    <button className="button button-primary" disabled={saving}>{saving ? 'Processing…' : 'Generate Payroll'}</button>
                  </div>
                </form>
              </section>

              <section className="panel activity-panel">
                <div className="panel-heading"><h2>Pending Approvals & Disbursements</h2></div>
                <PayrollTable records={payrolls.filter((p) => ['DRAFT', 'GENERATED', 'APPROVED'].includes(p.status))} role={role} onApprove={handleApprove} onPay={handlePay} />
              </section>
            </>
          )}

          {page === 'Payroll History' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">PAYSLIPS & RECORDS</div><h1><span>Payroll History</span> <span className="title-muted">&amp; Payslip Download</span></h1></div>
              </section>
              <section className="panel activity-panel">
                <div className="panel-heading"><h2>All Accessible Payroll Records</h2><span className="count-badge">{payrolls.length}</span></div>
                <PayrollTable records={payrolls} role={role} onApprove={handleApprove} onPay={handlePay} />
              </section>
            </>
          )}

          {page === 'Payroll Reports' && role !== 'EMPLOYEE' && (
            <>
              <section className="page-heading">
                <div><div className="eyebrow">FINANCIAL ANALYTICS</div><h1><span>Payroll</span> <span className="title-muted">Reports</span></h1></div>
                <input type="month" value={reportMonth} onChange={(e) => setReportMonth(e.target.value)} />
              </section>

              {monthlyReport?.summary && (
                <section className="stats-grid">
                  <article className="stat-card">
                    <div className="stat-top"><span>Total Gross Expenditure</span></div>
                    <strong className="stat-value">{currency(monthlyReport.summary.totalGrossSalary)}</strong>
                    <span className="stat-foot">{monthlyReport.summary.employeeCount} employees processed</span>
                  </article>
                  <article className="stat-card">
                    <div className="stat-top"><span>Total Deductions (PF + PT + LOP)</span></div>
                    <strong className="stat-value">{currency(monthlyReport.summary.totalDeductions)}</strong>
                    <span className="stat-foot">LOP: {currency(monthlyReport.summary.totalLopDeductions)}</span>
                  </article>
                  <article className="stat-card">
                    <div className="stat-top"><span>Total Net Payout</span></div>
                    <strong className="stat-value">{currency(monthlyReport.summary.totalNetExpenditure)}</strong>
                    <span className="stat-foot">Paid: {currency(monthlyReport.summary.totalPaidAmount)} · Pending: {currency(monthlyReport.summary.totalPendingAmount)}</span>
                  </article>
                </section>
              )}

              <section className="panel activity-panel">
                <div className="panel-heading"><h2>Department-Wise Payroll Breakdown ({reportMonth})</h2></div>
                <div className="table-scroll">
                  <table>
                    <thead><tr><th>DEPARTMENT</th><th>HEADCOUNT</th><th>BASIC</th><th>GROSS</th><th>DEDUCTIONS</th><th>NET PAYOUT</th></tr></thead>
                    <tbody>
                      {(deptReport?.departments ?? []).map((d) => (
                        <tr key={d.department}>
                          <td><strong>{d.department}</strong></td>
                          <td>{d.employeeCount}</td>
                          <td>{currency(d.totalBasicSalary)}</td>
                          <td>{currency(d.totalGrossSalary)}</td>
                          <td>{currency(d.totalDeductions)}</td>
                          <td><strong>{currency(d.totalNetSalary)}</strong></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            </>
          )}

          <footer className="footer">PeopleDesk HRMS & Payroll Microservices Platform <span>✳</span></footer>
        </div>
      </main>

      {showForm && (
        <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) setShowForm(false); }}>
          <section className="modal" role="dialog" aria-modal="true">
            <div className="modal-heading">
              <div><div className="eyebrow">GROW YOUR TEAM</div><h2>Register Employee</h2></div>
              <button className="close-button" onClick={() => setShowForm(false)}>×</button>
            </div>
            <form className="employee-form" onSubmit={saveEmployee}>
              <div className="two-col-form">
                <label>Employee ID (optional)<input type="number" min="1" value={form.id} onChange={(e) => setForm({ ...form, id: e.target.value })} placeholder="e.g. 101" /></label>
                <label>Full Name<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="e.g. Rohan Verma" /></label>
              </div>
              <div className="two-col-form">
                <label>Department<input required value={form.dept} onChange={(e) => setForm({ ...form, dept: e.target.value })} placeholder="Engineering" /></label>
                <label>Designation<input value={form.designation} onChange={(e) => setForm({ ...form, designation: e.target.value })} placeholder="Software Engineer" /></label>
              </div>
              <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="rohan@peopledesk.io" /></label>
              <label>Skills / Tech Stack<input value={form.progStack} onChange={(e) => setForm({ ...form, progStack: e.target.value })} placeholder="Java, Spring Boot, MySQL" /></label>
              <div className="modal-actions">
                <button type="button" className="button button-quiet" onClick={() => setShowForm(false)}>Cancel</button>
                <button type="submit" className="button button-primary" disabled={saving}>
                  {savingAction === 'employee'
                    ? <span className="button-loading"><LoadingSpinner />Saving...</span>
                    : 'Register'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}

function PayrollTable({ records, role, onApprove, onPay }) {
  if (!records || records.length === 0) {
    return <div className="empty-state small-empty">No payroll records found.</div>;
  }
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            <th>EMPLOYEE</th>
            <th>MONTH</th>
            <th>DAYS (P/W)</th>
            <th>GROSS</th>
            <th>DEDUCTIONS</th>
            <th>NET PAY</th>
            <th>STATUS</th>
            <th>ACTIONS</th>
          </tr>
        </thead>
        <tbody>
          {records.map((r) => (
            <tr key={r.id}>
              <td><strong>{r.employeeName}</strong> (#{r.employeeId})</td>
              <td>{r.payrollMonth}</td>
              <td>{r.payableDays} / {r.totalWorkingDays}</td>
              <td>{currency(r.grossSalary)}</td>
              <td>{currency(r.totalDeductions)}</td>
              <td><strong>{currency(r.netSalary)}</strong></td>
              <td><span className={`badge badge-${r.status}`}>{r.status}</span></td>
              <td style={{ display: 'flex', gap: 6 }}>
                {role !== 'EMPLOYEE' && r.status === 'GENERATED' && (
                  <button className="button button-soft btn-xs" onClick={() => onApprove(r.id)}>Approve</button>
                )}
                {role !== 'EMPLOYEE' && r.status === 'APPROVED' && (
                  <button className="button button-primary btn-xs" onClick={() => onPay(r.id)}>Mark Paid</button>
                )}
                <button
                  className="button button-quiet btn-xs"
                  onClick={() => api.downloadPayslip(r.id, `Payslip_EMP${r.employeeId}_${r.payrollMonth}.pdf`)}
                >
                  PDF Payslip
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default App;
