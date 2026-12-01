package io.github.kanchalvinod.ems.service;

import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.entity.Department;
import io.github.kanchalvinod.ems.entity.Employee;
import io.github.kanchalvinod.ems.exception.ResourceNotFoundException;
import io.github.kanchalvinod.ems.repository.DepartmentRepository;
import io.github.kanchalvinod.ems.repository.EmployeeRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void findById_throwsNotFound_whenItDoesNotExist() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");
    }

    @Test
    void findById_returnsEmployee_whenItExists() {
        // Arrange
        Department department = new Department();
        department.setId(1L);
        department.setName("Engineering");

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFirstName("Vinod");
        employee.setLastName("W");
        employee.setEmail("vinod@test.com");
        employee.setSalary(new BigDecimal("150000"));
        employee.setDepartment(department);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act
        EmployeeResponse result = employeeService.findById(1L);

        // Assert
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.firstName()).isEqualTo("Vinod");
        assertThat(result.departmentName()).isEqualTo("Engineering");
    }

    @Test
    void create_throwsAndNeverSaves_whenEmailAlreadyExists() {
        // Arrange
        EmployeeRequest request = new EmployeeRequest(
                "Copy", "User", "vinod@test.com", new BigDecimal("50000"), 1L);

        when(employeeRepository.existsByEmail("vinod@test.com")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already exists");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_throwsNotFoundAndNeverSaves_whenDepartmentDoesNotExist() {
        // Arrange
        EmployeeRequest request = new EmployeeRequest(
                "Sunil", "D", "sunil@test.com", new BigDecimal("70000"), 99L);

        when(employeeRepository.existsByEmail("sunil@test.com")).thenReturn(false); // email is new
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty()); // department missing

        // Act + Assert 1: it throws the right exception with the right message
        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Department 99 not found");

        // Assert 2: nothing reached the database
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_savesEmployeeWithRequestData_whenRequestIsValid() {
        // Arrange: the input
        EmployeeRequest request = new EmployeeRequest(
                "Kamal", "R", "kamal@test.com", new BigDecimal("80000"), 1L);

        Department department = new Department();
        department.setId(1L);
        department.setName("Engineering");

        // Arrange: what the fake "database" returns after saving
        Employee savedEmployee = new Employee();
        savedEmployee.setId(10L);
        savedEmployee.setFirstName("Kamal");
        savedEmployee.setLastName("R");
        savedEmployee.setEmail("kamal@test.com");
        savedEmployee.setSalary(new BigDecimal("80000"));
        savedEmployee.setDepartment(department);

        when(employeeRepository.existsByEmail("kamal@test.com")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedEmployee);

        // Act
        EmployeeResponse result = employeeService.create(request);

        // Assert 1: what came BACK (the response)
        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.departmentName()).isEqualTo("Engineering");

        // Assert 2: what was SENT to save (the captor = grabbing the order slip)
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee sentToSave = captor.getValue();

        assertThat(sentToSave.getFirstName()).isEqualTo("Kamal");
        assertThat(sentToSave.getLastName()).isEqualTo("R");
        assertThat(sentToSave.getEmail()).isEqualTo("kamal@test.com");
        assertThat(sentToSave.getSalary()).isEqualByComparingTo("80000");
        assertThat(sentToSave.getDepartment()).isSameAs(department);
    }
}