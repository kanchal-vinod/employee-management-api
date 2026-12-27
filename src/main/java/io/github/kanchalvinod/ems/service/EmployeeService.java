package io.github.kanchalvinod.ems.service;

import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.dto.PageResponse;
import io.github.kanchalvinod.ems.entity.Department;
import io.github.kanchalvinod.ems.entity.Employee;
import io.github.kanchalvinod.ems.exception.ResourceNotFoundException;
import io.github.kanchalvinod.ems.repository.DepartmentRepository;
import io.github.kanchalvinod.ems.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public PageResponse<EmployeeResponse> findAll(Pageable pageable) {
        return PageResponse.from(
                employeeRepository.findAll(pageable).map(this::toResponse));
    }

    public EmployeeResponse findById(Long id) {
        return toResponse(getEmployee(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }

        Employee employee = new Employee();
        applyRequest(employee, request);
        Employee saved = employeeRepository.save(employee);
        log.info("Employee {} created", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEmployee(id);
        if (employeeRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new IllegalArgumentException("Email already exists");
        }
        applyRequest(employee, request);
        log.info("Employee {} updated", id);
        return toResponse(employee);
    }

    @Transactional
    public void delete(Long id) {
        employeeRepository.delete(getEmployee(id));
        log.info("Employee {} deleted", id);
    }

    private Employee getEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " not found"));
    }

    private void applyRequest(Employee employee, EmployeeRequest request) {
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setSalary(request.salary());
        if (request.departmentId() != null) {
            Department department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department " + request.departmentId() + " not found"));
            employee.setDepartment(department);
        } else {
            employee.setDepartment(null);
        }
    }

    private EmployeeResponse toResponse(Employee e) {
        return new EmployeeResponse(
                e.getId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getSalary(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getCreatedAt()
        );
    }
}