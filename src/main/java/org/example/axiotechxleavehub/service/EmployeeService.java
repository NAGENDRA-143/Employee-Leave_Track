package org.example.axiotechxleavehub.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import lombok.RequiredArgsConstructor;

import org.example.axiotechxleavehub.dto.request.DeleteAccountRequest;
import org.example.axiotechxleavehub.dto.request.EmployeeApprovalRequest;
import org.example.axiotechxleavehub.dto.request.EmployeeProfileUpdateRequest;
import org.example.axiotechxleavehub.dto.response.EmployeeApprovalResponse;
import org.example.axiotechxleavehub.dto.response.EmployeeResponse;
import org.example.axiotechxleavehub.dto.response.ProfileUploadResponseDTO;
import org.example.axiotechxleavehub.entity.Employee;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.Department;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.enums.Role;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;
import org.example.axiotechxleavehub.exception.BadRequestException;
import org.example.axiotechxleavehub.exception.ForbiddenException;
import org.example.axiotechxleavehub.exception.ResourceNotFoundException;
import org.example.axiotechxleavehub.mapper.EmployeeMapper;
import org.example.axiotechxleavehub.repository.EmployeeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final S3Service s3Service;
    private  final ObjectMapper objectMapper;
    private final Validator validator;
    private final PasswordEncoder passwordEncoder;


    @Transactional
    public EmployeeResponse updateProfile(
            UUID employeeId,
            String data,
            MultipartFile profilePhoto) {

        // 1. Get logged-in employee from JWT
        Employee employee = getLoggedInEmployee();

        // 2. Validate path employee ID with JWT employee ID
        if (employeeId == null ||
                !employee.getId().equals(employeeId)) {

            throw new ForbiddenException(
                    "Insufficient permissions to update this profile"
            );
        }

        EmployeeProfileUpdateRequest request = null;

        // 3. Convert JSON data and validate request
        if (data != null && !data.isBlank()) {

            try {
                request = objectMapper.readValue(
                        data,
                        EmployeeProfileUpdateRequest.class
                );

                if (request == null) {
                    throw new BadRequestException(
                            "Invalid employee request"
                    );
                }

                Set<ConstraintViolation<EmployeeProfileUpdateRequest>> violations =
                        validator.validate(request);

                if (!violations.isEmpty()) {

                    List<String> errors = violations.stream()
                            .map(ConstraintViolation::getMessage)
                            .toList();

                    throw new BadRequestException(
                            String.join(", ", errors)
                    );
                }

            } catch (JsonProcessingException e) {
                throw new BadRequestException(
                        "Invalid employee request"
                );
            }
        }

        // 4. Validate empty profile image
        if (profilePhoto != null && profilePhoto.isEmpty()) {
            throw new BadRequestException(
                    "Profile image cannot be empty"
            );
        }

        // 5. Validate empty update request
        if ((request == null || (
                request.getFirstName() == null
                        && request.getLastName() == null
                        && request.getMobileNumber() == null
                        && request.getDateOfBirth() == null
                        && request.getDepartment() == null
                        && request.getDesignation() == null
                        && request.getManagerId() == null))
                && profilePhoto == null) {

            throw new BadRequestException(
                    "No profile details provided to update"
            );
        }

        // 6. Update employee details if provided
        if (request != null) {

            // Update first name
            if (request.getFirstName() != null) {
                employee.setFirstName(
                        request.getFirstName().trim()
                );
            }

            // Update last name
            if (request.getLastName() != null) {
                employee.setLastName(
                        request.getLastName().trim()
                );
            }

            // Update mobile number
            if (request.getMobileNumber() != null) {

                String mobileNumber =
                        request.getMobileNumber().trim();

                if (mobileNumber.isBlank()) {
                    throw new BadRequestException(
                            "Mobile number cannot be blank"
                    );
                }

                if (!mobileNumber.equals(employee.getMobileNumber())
                        && employeeRepository.existsByMobileNumber(
                        mobileNumber)) {

                    throw new BadRequestException(
                            "Mobile number already exists"
                    );
                }

                employee.setMobileNumber(mobileNumber);
            }

            // Update date of birth
            if (request.getDateOfBirth() != null) {

                if (employee.getJoiningDate() != null
                        && !employee.getJoiningDate()
                        .isAfter(request.getDateOfBirth())) {

                    throw new BadRequestException(
                            "Date of birth must be before joining date"
                    );
                }

                employee.setDateOfBirth(
                        request.getDateOfBirth()
                );
            }

            // Update department
            if (request.getDepartment() != null) {
                employee.setDepartment(
                        request.getDepartment()
                );
            }

            // Update designation
            if (request.getDesignation() != null) {

                String designation =
                        request.getDesignation().trim();

                if (designation.isBlank()) {
                    throw new BadRequestException(
                            "Designation cannot be blank"
                    );
                }

                employee.setDesignation(designation);
            }

            // Update reporting manager
            if (request.getManagerId() != null) {

                Employee manager = employeeRepository
                        .findByIdAndIsDeletedFalse(
                                request.getManagerId()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Reporting manager not found"
                                )
                        );

                if ((manager.getRole() != Role.MANAGER
                        && manager.getRole() != Role.ADMIN)
                        || manager.getRegistrationStatus()
                        != RegistrationStatus.APPROVED
                        || manager.getAccountStatus()
                        != AccountStatus.ACTIVE) {

                    throw new BadRequestException(
                            "Invalid reporting manager"
                    );
                }

                // Validate reporting hierarchy
                Employee currentManager = manager;
                Set<UUID> visited = new HashSet<>();

                while (currentManager != null) {

                    if (currentManager.getId().equals(employee.getId())
                            || !visited.add(currentManager.getId())) {

                        throw new BadRequestException(
                                "Invalid reporting hierarchy"
                        );
                    }

                    currentManager = currentManager.getManager();
                }

                employee.setManager(manager);
            }
        }

        // 7. Upload profile image if provided
        if (profilePhoto != null && !profilePhoto.isEmpty()) {

            try {

                ProfileUploadResponseDTO uploadResponse =
                        s3Service.uploadProfileImage(
                                "profiles",
                                "employee",
                                employee.getId(),
                                profilePhoto
                        );

                employee.setProfileImage(
                        uploadResponse.getObjectUrl()
                );

            } catch (IllegalArgumentException e) {

                throw new BadRequestException(e.getMessage());

            } catch (Exception e) {
            }
        }

        // 8. Save updated employee
        Employee savedEmployee =
                employeeRepository.saveAndFlush(employee);

        // 9. Return updated employee response
        return employeeMapper.toEmployeeResponse(savedEmployee);
    }



    @Transactional
    public EmployeeResponse getEmployeeById(UUID employeeId) {

        Employee loggedInEmployee = getLoggedInEmployee();

        Employee employee = employeeRepository
                .findByIdAndIsDeletedFalse(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        boolean isOwnProfile = loggedInEmployee.getId()
                .equals(employee.getId());

        boolean isAdmin = loggedInEmployee.getRole() == Role.ADMIN;

        boolean isAssignedManager =
                loggedInEmployee.getRole() == Role.MANAGER
                        && employee.getManager() != null
                        && employee.getManager().getId()
                        .equals(loggedInEmployee.getId());

        if (!isOwnProfile && !isAdmin && !isAssignedManager) {

            throw new ForbiddenException(
                    "You do not have permission to access this employee");
        }

        return employeeMapper.toEmployeeResponse(employee);
    }

    @Transactional
    public List<EmployeeResponse> getAllEmployees(
            RegistrationStatus registrationStatus,
            AccountStatus accountStatus,
            Department department,
            String search) {

        Employee loggedInEmployee = getLoggedInEmployee();

        validateManagerOrAdmin(loggedInEmployee);

        List<Employee> employees;

        if (loggedInEmployee.getRole() == Role.ADMIN) {

            employees = employeeRepository.findByIsDeletedFalse();

        } else {

            employees = employeeRepository
                    .findByManager_IdAndIsDeletedFalse(
                            loggedInEmployee.getId());
        }

        return employees.stream()
                .filter(employee -> registrationStatus == null
                        || employee.getRegistrationStatus() == registrationStatus)
                .filter(employee -> accountStatus == null
                        || employee.getAccountStatus() == accountStatus)
                .filter(employee -> department == null
                        || employee.getDepartment() == department)
                .filter(employee -> matchesSearch(employee, search))
                .map(employeeMapper::toEmployeeResponse)
                .toList();
    }


    @Transactional
    public void deleteAccount(DeleteAccountRequest request) {

        Employee employee = getLoggedInEmployee();

        // Validate employee role
        if (employee.getRole() != Role.EMPLOYEE) {
            throw new ForbiddenException(
                    "Only employees can delete their own accounts");
        }

        // Validate email
        if (!employee.getEmail().equalsIgnoreCase(
                request.getEmail().trim())) {

            throw new BadRequestException(
                    "Email does not match your account");
        }

        // Validate password
        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                request.getPassword(), employee.getPassword())) {

            throw new BadRequestException("Incorrect password");
        }

        // Soft delete employee account
        employee.setDeleted(true);
        employee.setAccountStatus(AccountStatus.INACTIVE);
        employee.setSecurityCode(null);

        employeeRepository.saveAndFlush(employee);
    }

    public List<Department> getDepartments() {
        return List.of(Department.values());
    }

    public List<String> getDesignations(Department department) {
        return department.getDesignations();
    }

    private Employee getLoggedInEmployee() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Unauthorized access");
        }

        UUID employeeId = (UUID) authentication.getPrincipal();

        Employee employee = employeeRepository
                .findByIdAndIsDeletedFalse(employeeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid authenticated employee"));

        if (employee.getRegistrationStatus() != RegistrationStatus.APPROVED
                || employee.getAccountStatus() != AccountStatus.ACTIVE) {

            throw new ForbiddenException("Employee account is not active");
        }

        return employee;
    }



    private void validateManagerOrAdmin(Employee employee) {

        if (employee.getRole() != Role.MANAGER
                && employee.getRole() != Role.ADMIN) {

            throw new ForbiddenException("Access denied");
        }
    }

    private boolean matchesSearch(Employee employee, String search) {

        if (search == null || search.isBlank()) {
            return true;
        }

        String keyword = search.trim().toLowerCase(Locale.ROOT);

        String fullName = (
                employee.getFirstName() + " "
                        + (employee.getLastName() == null
                        ? "" : employee.getLastName())
        ).toLowerCase(Locale.ROOT);

        return fullName.contains(keyword)
                || employee.getEmployeeCode()
                .toLowerCase(Locale.ROOT)
                .contains(keyword);
    }
}