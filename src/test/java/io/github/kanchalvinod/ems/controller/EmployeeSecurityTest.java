package io.github.kanchalvinod.ems.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import io.github.kanchalvinod.ems.config.SecurityConfig;
import io.github.kanchalvinod.ems.service.EmployeeService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.http.MediaType;

import io.github.kanchalvinod.ems.dto.EmployeeResponse;

@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LW11c3QtYmUtMzItYnl0ZXMhIQ==")
class EmployeeSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    EmployeeService employeeService;

    @Test
    void getEmployees_returns401_whenNoToken() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteEmployee_returns403_whenManager() throws Exception {
        mockMvc.perform(delete("/api/v1/employees/1")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGER"))))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).delete(any());
    }

    @Test
    void createEmployee_returns201_whenHrAdmin() throws Exception {
        // Arrange: what the fake service returns
        EmployeeResponse saved = new EmployeeResponse(
                10L, "Nimal", "Perera", "nimal@test.com",
                new BigDecimal("150000.00"), "Engineering", LocalDateTime.now());
        when(employeeService.create(any())).thenReturn(saved);

        String body = """
                {
                  "firstName": "Nimal",
                  "lastName": "Perera",
                  "email": "nimal@test.com",
                  "salary": 150000.00,
                  "departmentId": 1
                }
                """;

        // Act + Assert
        mockMvc.perform(post("/api/v1/employees")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        verify(employeeService).create(any());
    }
}