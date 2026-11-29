package io.github.kanchalvinod.ems.repository;

import io.github.kanchalvinod.ems.entity.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Override
    @EntityGraph(attributePaths = "department")
    List<Employee> findAll();

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);
}