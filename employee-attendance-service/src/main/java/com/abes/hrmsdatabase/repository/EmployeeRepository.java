package com.abes.hrmsdatabase.repository;

import com.abes.hrmsdatabase.model.Employee;
import com.abes.hrmsdatabase.model.EmploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<Employee> findByEmailIgnoreCase(String email);

    List<Employee> findByEmploymentStatus(EmploymentStatus status);

    List<Employee> findByDeptIgnoreCase(String dept);

    @Query("SELECT COALESCE(MAX(e.id), 100) FROM Employee e")
    Integer findMaxEmployeeId();
}
