package io.github.kanchalvinod.ems.controller;

import io.github.kanchalvinod.ems.dto.ApiResponse;
import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.dto.PageResponse;
import io.github.kanchalvinod.ems.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public ApiResponse<PageResponse<EmployeeResponse>> findAll(
        @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
    return ApiResponse.ok(employeeService.findAll(pageable), "Employees fetched");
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