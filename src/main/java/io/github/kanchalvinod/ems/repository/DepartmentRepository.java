package io.github.kanchalvinod.ems.repository;

import io.github.kanchalvinod.ems.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    boolean existsByName(String name);
}