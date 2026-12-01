package io.github.kanchalvinod.ems.service;

import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.dto.PageResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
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

    @Test
    void findAll_returnsMappedPageWithTotals_whenEmployeesExist() {
        // Arrange
        Department engineering = new Department();
        engineering.setId(1L);
        engineering.setName("Engineering");

        Pageable pageable = PageRequest.of(0, 2); // page 0, 2 per page
        List<Employee> rows = List.of(
                employee(1L, "Vinod", engineering),
                employee(2L, "Amal", engineering));
        Page<Employee> page = new PageImpl<>(rows, pageable, 25); // 2 rows shown, 25 in total

        when(employeeRepository.findAll(pageable)).thenReturn(page);

        // Act
        PageResponse<EmployeeResponse> result = employeeService.findAll(pageable);

        // Assert: the rows were mapped
        assertThat(result.content()).hasSize(2);
        assertThat(result.content().get(0).firstName()).isEqualTo("Vinod");
        assertThat(result.content().get(0).departmentName()).isEqualTo("Engineering");

        // Assert: the page info is correct
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(25);
        assertThat(result.totalPages()).isEqualTo(13); // 25 / 2, rounded up
    }

    @Test
    void findAll_returnsEmptyPage_whenNoEmployees() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(employeeRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        // Act
        PageResponse<EmployeeResponse> result = employeeService.findAll(pageable);

        // Assert: a normal, empty response, not null and not an error
        assertThat(result.content()).isNotNull().isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    // Helper: builds a test employee in one line
    private Employee employee(Long id, String firstName, Department department) {
        Employee e = new Employee();
        e.setId(id);
        e.setFirstName(firstName);
        e.setLastName("Test");
        e.setEmail(firstName.toLowerCase() + "@test.com");
        e.setSalary(new BigDecimal("100000"));
        e.setDepartment(department);
        return e;
    }

    @Test
    void update_changesExistingEmployee_whenRequestIsValid() {
        // Arrange
        Department finance = new Department();
        finance.setId(2L);
        finance.setName("Finance");

        Employee existing = employee(5L, "Vinod", null); // id 5, no department yet
        EmployeeRequest request = new EmployeeRequest(
                "Vinod", "Wijesooriya", "vinod.new@test.com", new BigDecimal("160000"), 2L);

        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(finance));

        // Act
        EmployeeResponse result = employeeService.update(5L, request);

        // Assert: the SAME entity (id 5) was changed in place
        assertThat(existing.getId()).isEqualTo(5L);
        assertThat(existing.getLastName()).isEqualTo("Wijesooriya");
        assertThat(existing.getEmail()).isEqualTo("vinod.new@test.com");
        assertThat(existing.getSalary()).isEqualByComparingTo("160000");
        assertThat(existing.getDepartment()).isSameAs(finance);

        // Assert: the response reflects the change
        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.departmentName()).isEqualTo("Finance");
    }

    @Test
    void update_throwsNotFound_whenEmployeeDoesNotExist() {
        EmployeeRequest request = new EmployeeRequest(
                "X", "Y", "x@test.com", new BigDecimal("1000"), 1L);
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");
    }

    @Test
    void update_throwsNotFound_whenDepartmentDoesNotExist() {
        Employee existing = employee(5L, "Vinod", null);
        EmployeeRequest request = new EmployeeRequest(
                "Vinod", "W", "vinod@test.com", new BigDecimal("150000"), 99L);

        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.update(5L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Department 99 not found");
    }

    @Test
    void update_throwsAndLeavesEmployeeUnchanged_whenEmailBelongsToAnotherEmployee() {
        Employee existing = employee(5L, "Vinod", null); // email: vinod@test.com
        EmployeeRequest request = new EmployeeRequest(
                "Vinod", "W", "amal@test.com", new BigDecimal("150000"), null);

        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailAndIdNot("amal@test.com", 5L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.update(5L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already exists");

        assertThat(existing.getEmail()).isEqualTo("vinod@test.com"); // not overwritten
    }

    @Test
    void delete_removesEmployee_whenItExists() {
        // Arrange
        Employee existing = employee(5L, "Vinod", null);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));

        // Act
        employeeService.delete(5L);

        // Assert: the exact employee we loaded was passed to delete
        verify(employeeRepository).delete(existing);
    }

    @Test
    void delete_throwsNotFoundAndDeletesNothing_whenEmployeeDoesNotExist() {
        // Arrange
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> employeeService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");

        verify(employeeRepository, never()).delete(any());
    }
}