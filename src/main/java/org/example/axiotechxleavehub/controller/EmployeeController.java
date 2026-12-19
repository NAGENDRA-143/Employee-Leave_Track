package org.example.axiotechxleavehub.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.example.axiotechxleavehub.dto.ApiResponse;
import org.example.axiotechxleavehub.dto.request.DeleteAccountRequest;
import org.example.axiotechxleavehub.dto.request.EmployeeApprovalRequest;
import org.example.axiotechxleavehub.dto.request.EmployeeProfileUpdateRequest;
import org.example.axiotechxleavehub.dto.response.EmployeeApprovalResponse;
import org.example.axiotechxleavehub.dto.response.EmployeeResponse;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.Department;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.service.EmployeeService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @PutMapping(
            value = "/{employeeId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateProfile(

            @PathVariable UUID employeeId,

            @RequestPart(value = "data", required = false)
            String data,

            @RequestPart(value = "profilePhoto", required = false)
            MultipartFile profilePhoto) {

        EmployeeResponse response =
                employeeService.updateProfile(
                        employeeId,
                        data,
                        profilePhoto
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        response,
                        "Profile updated successfully"
                )
        );
    }
    @GetMapping("/{employeeId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(
            @PathVariable UUID employeeId) {

        EmployeeResponse response = employeeService.getEmployeeById(employeeId);

        return new ResponseEntity<>(
                ApiResponse.success(response, "Employee details fetched successfully"),
                HttpStatus.OK);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<EmployeeResponse>>> getAllEmployees(
            @RequestParam(required = false) RegistrationStatus registrationStatus,
            @RequestParam(required = false) AccountStatus accountStatus,
            @RequestParam(required = false) Department department,
            @RequestParam(required = false) String search) {

        List<EmployeeResponse> response = employeeService.getAllEmployees(
                registrationStatus, accountStatus, department, search);

        return new ResponseEntity<>(
                ApiResponse.success(response, "Get all employees successful"),
                HttpStatus.OK);
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @Valid @RequestBody DeleteAccountRequest request) {

        employeeService.deleteAccount(request);

        return ResponseEntity.ok(
                ApiResponse.success(null, "Account deleted successfully"));
    }

    @GetMapping("/departments")
    public ResponseEntity<ApiResponse<List<Department>>> getDepartments() {

        List<Department> response = employeeService.getDepartments();

        return ResponseEntity.ok(
                ApiResponse.success(response, "Departments fetched successfully"));
    }


    @GetMapping("/departments/{department}/designations")
    public ResponseEntity<ApiResponse<List<String>>> getDesignations(
            @PathVariable Department department) {

        List<String> response = employeeService.getDesignations(department);

        return ResponseEntity.ok(
                ApiResponse.success(response, "Designations fetched successfully"));
    }

}