package io.github.kanchalvinod.ems.controller;

import io.github.kanchalvinod.ems.dto.ApiResponse;
import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public ApiResponse<List<EmployeeResponse>> findAll() {
        return ApiResponse.ok(employeeService.findAll(), "Employees fetched");
    }

    @GetMapping("/{id}")
    public ApiResponse<EmployeeResponse> findById(@PathVariable Long id) {
        return ApiResponse.ok(employeeService.findById(id), "Employee fetched");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.ok(employeeService.create(request), "Employee created");
    }

    @PutMapping("/{id}")
    public ApiResponse<EmployeeResponse> update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.ok(employeeService.update(id, request), "Employee updated");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ApiResponse.ok(null, "Employee deleted");
    }
}