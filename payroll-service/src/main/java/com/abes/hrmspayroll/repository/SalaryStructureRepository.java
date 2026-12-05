package com.abes.hrmspayroll.repository;

import com.abes.hrmspayroll.entity.SalaryStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {

    Optional<SalaryStructure> findByEmployeeId(Integer employeeId);

    boolean existsByEmployeeId(Integer employeeId);

    List<SalaryStructure> findByActiveTrue();
}
