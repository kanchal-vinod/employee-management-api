package io.github.kanchalvinod.ems.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kanchalvinod.ems.dto.EmployeeRequest;
import io.github.kanchalvinod.ems.dto.EmployeeResponse;
import io.github.kanchalvinod.ems.dto.PageResponse;
import io.github.kanchalvinod.ems.entity.Department;
import io.github.kanchalvinod.ems.entity.Employee;
import io.github.kanchalvinod.ems.exception.ResourceNotFoundException;
import io.github.kanchalvinod.ems.repository.DepartmentRepository;
import io.github.kanchalvinod.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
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

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private EmployeeService employeeService;

    // Shared test data: rebuilt fresh before EVERY test
    private Department engineering;
    private Department finance;
    private Employee existing; // id 5, "Vinod", vinod@test.com, Engineering

    @BeforeEach
    void setUp() {
        engineering = department(1L, "Engineering");
        finance = department(2L, "Finance");
        existing = employee(5L, "Vinod", engineering);
    }

    // ---------- findById ----------

    @Test
    void findById_throwsNotFound_whenItDoesNotExist() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");
    }

    @Test
    void findById_returnsEmployee_whenItExists() {
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));

        EmployeeResponse result = employeeService.findById(5L);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.firstName()).isEqualTo("Vinod");
        assertThat(result.departmentName()).isEqualTo("Engineering");
    }

    // ---------- create ----------

    @Test
    void create_throwsAndNeverSaves_whenEmailAlreadyExists() {
        EmployeeRequest request = new EmployeeRequest(
                "Copy", "User", "vinod@test.com", new BigDecimal("50000"), 1L);
        when(employeeRepository.existsByEmail("vinod@test.com")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already exists");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_throwsNotFoundAndNeverSaves_whenDepartmentDoesNotExist() {
        EmployeeRequest request = new EmployeeRequest(
                "Sunil", "D", "sunil@test.com", new BigDecimal("70000"), 99L);
        when(employeeRepository.existsByEmail("sunil@test.com")).thenReturn(false);
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Department 99 not found");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_savesEmployeeWithRequestData_whenRequestIsValid() {
        EmployeeRequest request = new EmployeeRequest(
                "Kamal", "R", "kamal@test.com", new BigDecimal("80000"), 1L);
        when(employeeRepository.existsByEmail("kamal@test.com")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(engineering));
        when(employeeRepository.save(any(Employee.class)))
                .thenReturn(employee(10L, "Kamal", engineering));

        EmployeeResponse result = employeeService.create(request);

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.departmentName()).isEqualTo("Engineering");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee sentToSave = captor.getValue();
        assertThat(sentToSave.getFirstName()).isEqualTo("Kamal");
        assertThat(sentToSave.getLastName()).isEqualTo("R");
        assertThat(sentToSave.getEmail()).isEqualTo("kamal@test.com");
        assertThat(sentToSave.getSalary()).isEqualByComparingTo("80000");
        assertThat(sentToSave.getDepartment()).isSameAs(engineering);
    }

    // ---------- findAll ----------

    @Test
    void findAll_returnsMappedPageWithTotals_whenEmployeesExist() {
        Pageable pageable = PageRequest.of(0, 2);
        Page<Employee> page = new PageImpl<>(List.of(
                employee(1L, "Vinod", engineering),
                employee(2L, "Amal", engineering)), pageable, 25);
        when(employeeRepository.findAll(pageable)).thenReturn(page);

        PageResponse<EmployeeResponse> result = employeeService.findAll(pageable);

        assertThat(result.content()).hasSize(2);
        assertThat(result.content().get(0).firstName()).isEqualTo("Vinod");
        assertThat(result.content().get(0).departmentName()).isEqualTo("Engineering");
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(25);
        assertThat(result.totalPages()).isEqualTo(13);
    }

    @Test
    void findAll_returnsEmptyPage_whenNoEmployees() {
        Pageable pageable = PageRequest.of(0, 20);
        when(employeeRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        PageResponse<EmployeeResponse> result = employeeService.findAll(pageable);

        assertThat(result.content()).isNotNull().isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    // ---------- update ----------

    @Test
    void update_changesExistingEmployee_whenRequestIsValid() {
        EmployeeRequest request = new EmployeeRequest(
                "Vinod", "Wijesooriya", "vinod.new@test.com", new BigDecimal("160000"), 2L);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(finance));

        EmployeeResponse result = employeeService.update(5L, request);

        assertThat(existing.getLastName()).isEqualTo("Wijesooriya");
        assertThat(existing.getEmail()).isEqualTo("vinod.new@test.com");
        assertThat(existing.getSalary()).isEqualByComparingTo("160000");
        assertThat(existing.getDepartment()).isSameAs(finance);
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
        EmployeeRequest request = new EmployeeRequest(
                "Vinod", "W", "amal@test.com", new BigDecimal("150000"), null);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailAndIdNot("amal@test.com", 5L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.update(5L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already exists");

        assertThat(existing.getEmail()).isEqualTo("vinod@test.com");
    }

    // ---------- delete ----------

    @Test
    void delete_removesEmployee_whenItExists() {
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));

        employeeService.delete(5L);

        verify(employeeRepository).delete(existing);
    }

    @Test
    void delete_throwsNotFoundAndDeletesNothing_whenEmployeeDoesNotExist() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");

        verify(employeeRepository, never()).delete(any());
    }

    // ---------- helpers ----------

    private Department department(Long id, String name) {
        Department d = new Department();
        d.setId(id);
        d.setName(name);
        return d;
    }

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
}