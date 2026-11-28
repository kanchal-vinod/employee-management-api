package io.github.kanchalvinod.ems.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record EmployeeRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email String email,
        @NotNull @DecimalMin("0.00") BigDecimal salary,
        Long departmentId
) {}