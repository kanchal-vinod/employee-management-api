package io.github.kanchalvinod.ems.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EmployeeResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        BigDecimal salary,
        String departmentName,
        LocalDateTime createdAt
) {}