package com.abes.hrmspayroll.repository;

import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.entity.PayrollStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRecordRepository extends JpaRepository<PayrollRecord, Long> {

    boolean existsByEmployeeIdAndPayrollMonthAndStatusNot(
            Integer employeeId, String payrollMonth, PayrollStatus excludedStatus);

    Optional<PayrollRecord> findByEmployeeIdAndPayrollMonth(Integer employeeId, String payrollMonth);

    List<PayrollRecord> findByEmployeeIdOrderByPayrollMonthDesc(Integer employeeId);

    List<PayrollRecord> findByPayrollMonthOrderByEmployeeIdAsc(String payrollMonth);

    List<PayrollRecord> findByStatusInOrderByPayrollMonthDescEmployeeIdAsc(Collection<PayrollStatus> statuses);

    boolean existsByEmployeeIdAndStatusIn(Integer employeeId, Collection<PayrollStatus> statuses);
}
