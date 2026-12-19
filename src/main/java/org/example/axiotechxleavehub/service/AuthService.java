package org.example.axiotechxleavehub.service;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

import org.example.axiotechxleavehub.config.JwtService;
import org.example.axiotechxleavehub.dto.request.*;
import org.example.axiotechxleavehub.dto.response.*;
import org.example.axiotechxleavehub.entity.Employee;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.enums.Role;
import org.example.axiotechxleavehub.exception.BadRequestException;
import org.example.axiotechxleavehub.exception.DuplicateResourceException;
import org.example.axiotechxleavehub.exception.ForbiddenException;
import org.example.axiotechxleavehub.exception.ResourceNotFoundException;
import org.example.axiotechxleavehub.mapper.EmployeeMapper;
import org.example.axiotechxleavehub.repository.EmployeeRepository;
import org.example.axiotechxleavehub.util.EmployeeCodeGenerator;
import org.example.axiotechxleavehub.util.SecurityCodeGenerator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeCodeGenerator employeeCodeGenerator;
    private final SecurityCodeGenerator securityCodeGenerator;
    private final JwtService jwtService;
    private final EmailService emailService;

    @Value("${company.name}")
    private String companyName;

    @Value("${security.code.expiry-minutes}")
    private long securityCodeExpiryMinutes;

    @Transactional
    public EmployeeRegistrationResponse registerEmployee(EmployeeRegistrationRequest request) {
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String mobileNumber = request.getMobileNumber().trim();

        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists");
        }

        if (employeeRepository.existsByMobileNumber(mobileNumber)) {
            throw new DuplicateResourceException("Mobile number already exists");
        }

        validatePassword(request.getPassword());

        if (request.getRole() != Role.EMPLOYEE
                && request.getRole() != Role.MANAGER) {
            throw new BadRequestException("Invalid registration role");
        }

        if (!request.getJoiningDate().isAfter(request.getDateOfBirth())) {
            throw new BadRequestException("Joining date must be after date of birth");
        }

        Employee manager = null;

        if (request.getRole() == Role.EMPLOYEE) {
            if (request.getManagerId() == null) {
                throw new BadRequestException("Reporting manager is required for employee");
            }

            manager = employeeRepository
                    .findByIdAndIsDeletedFalse(request.getManagerId())
                    .orElseThrow(() -> new BadRequestException("Invalid reporting manager"));

            validateReportingManager(manager);
        }

        if (request.getRole() == Role.MANAGER
                && request.getManagerId() != null) {
            throw new BadRequestException("Manager ID is not required for manager registration");
        }

        Employee employee = employeeMapper.toEntity(request);

        employee.setEmail(email);
        employee.setMobileNumber(mobileNumber);

        employee.setEmployeeCode(employeeCodeGenerator.generateEmployeeCode());

        employee.setPassword(passwordEncoder.encode(request.getPassword()));

        employee.setManager(manager);
        employee.setCompany(companyName);
        employee.setRole(request.getRole());

        if (request.getRole() == Role.MANAGER) {
            employee.setRegistrationStatus(RegistrationStatus.APPROVED);
            employee.setAccountStatus(AccountStatus.ACTIVE);
        } else {
            employee.setRegistrationStatus(RegistrationStatus.PENDING);
            employee.setAccountStatus(AccountStatus.INACTIVE);
        }

        employee.setDeleted(false);

        Employee savedEmployee = employeeRepository.save(employee);

        return employeeMapper.toRegistrationResponse(savedEmployee);
    }

    @Transactional
    public EmployeeLoginResponse login(EmployeeLoginRequest request) {
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Invalid email or password");
        }

        Employee employee = employeeRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), employee.getPassword())) {
            throw new BadRequestException("Invalid email or password");
        }

        validateEmployeeAccount(employee);

        String accessToken = jwtService.generateAccessToken(employee);

        String refreshToken = jwtService.generateRefreshToken(employee);

        employee.setLastLoginAt(LocalDateTime.now());

        Employee savedEmployee = employeeRepository.saveAndFlush(employee);

        return new EmployeeLoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                employeeMapper.toEmployeeResponse(savedEmployee)
        );
    }

    @Transactional
    public EmployeeApprovalResponse approveEmployee(
            UUID employeeId,
            EmployeeApprovalRequest request) {

        Employee loggedInEmployee = getLoggedInEmployee();

        validateManagerOrAdmin(loggedInEmployee);

        Employee employee = employeeRepository
                .findByIdForApproval(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (loggedInEmployee.getRole() == Role.MANAGER) {

            if (employee.getManager() == null || !employee.getManager().getId()
                    .equals(loggedInEmployee.getId())) {

                throw new ForbiddenException("You can only approve or reject your assigned employees");
            }
        }

        if (employee.getId().equals(loggedInEmployee.getId())) {

            throw new ForbiddenException("You cannot approve or reject your own registration");
        }

        if (employee.getRegistrationStatus() != RegistrationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Employee registration has already been processed");
        }

        RegistrationStatus status = request.getRegistrationStatus();

        if (status != RegistrationStatus.APPROVED
                && status != RegistrationStatus.REJECTED) {

            throw new BadRequestException("Registration status must be APPROVED or REJECTED");
        }

        if (status == RegistrationStatus.APPROVED) {

            employee.setRegistrationStatus(RegistrationStatus.APPROVED);
            employee.setAccountStatus(AccountStatus.ACTIVE);
            employee.setApprovedBy(loggedInEmployee);
            employee.setApprovedAt(LocalDateTime.now());
            employee.setRejectionReason(null);

        } else {

            if (request.getRejectionReason() == null
                    || request.getRejectionReason().isBlank()) {

                throw new BadRequestException("Rejection reason is required");
            }

            employee.setRegistrationStatus(RegistrationStatus.REJECTED);
            employee.setAccountStatus(AccountStatus.INACTIVE);
            employee.setRejectionReason(
                    request.getRejectionReason().trim());
            employee.setApprovedBy(null);
            employee.setApprovedAt(null);
        }

        Employee savedEmployee = employeeRepository.saveAndFlush(employee);

        return employeeMapper.toApprovalResponse(savedEmployee);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Unauthorized access");
        }

        UUID employeeId = UUID.fromString(authentication.getName());

        Employee employee = employeeRepository
                .findByIdForPasswordReset(employeeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid authenticated employee"));

        // Validate employee account
        validateEmployeeAccount(employee);

        // Validate current password
        if (request.getCurrentPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                request.getCurrentPassword(), employee.getPassword())) {

            throw new BadRequestException("Current password is incorrect");
        }

        // Validate new password
        validatePassword(request.getNewPassword());

        // Check current and new passwords are different
        if (passwordEncoder.matches(
                request.getNewPassword(), employee.getPassword())) {

            throw new BadRequestException(
                    "New password must be different from current password");
        }

        // Encode and update new password
        employee.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        // Clear existing password reset security code
        employee.setSecurityCode(null);

        // Save updated password
        employeeRepository.saveAndFlush(employee);
    }

    private void validatePassword(String password) {

        if (password.length() < 8) {
            throw new BadRequestException(
                    "Password must contain at least 8 characters");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException(
                    "Password must not exceed 72 bytes");
        }
    }

    private void validateReportingManager(Employee manager) {
        if (manager.getRole() != Role.MANAGER
                && manager.getRole() != Role.ADMIN) {
            throw new BadRequestException("Invalid reporting manager");
        }

        if (manager.getRegistrationStatus() != RegistrationStatus.APPROVED) {
            throw new BadRequestException("Reporting manager registration is not approved");
        }

        if (manager.getAccountStatus() != AccountStatus.ACTIVE
                || manager.isDeleted()) {
            throw new BadRequestException("Reporting manager account is not active");
        }
    }

    private void validateEmployeeAccount(Employee employee) {
        if (employee.isDeleted()) {
            throw new ForbiddenException("Employee account has been deleted");
        }

        if (employee.getRegistrationStatus() == RegistrationStatus.PENDING) {
            throw new ForbiddenException("Employee registration is pending approval");
        }

        if (employee.getRegistrationStatus() == RegistrationStatus.REJECTED) {
            throw new ForbiddenException("Employee registration has been rejected");
        }

        if (employee.getRegistrationStatus() != RegistrationStatus.APPROVED) {
            throw new ForbiddenException("Employee registration is not approved");
        }

        if (employee.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Employee account has been suspended");
        }

        if (employee.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("Employee account is not active");
        }
    }


    @Transactional(readOnly = true)
    public List<ReportingManagerResponse> getReportingManagers() {

        return employeeRepository
                .findByRoleAndRegistrationStatusAndAccountStatusAndIsDeletedFalse(
                        Role.MANAGER,
                        RegistrationStatus.APPROVED,
                        AccountStatus.ACTIVE
                )
                .stream()
                .map(employeeMapper::toReportingManagerResponse)
                .toList();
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

            throw new ForbiddenException(
                    "Only managers and admins can access this resource");
        }
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Employee employee = employeeRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException(
                         email + " is not registered"));

        if (employee == null
                || employee.isDeleted()
                || employee.getRegistrationStatus() != RegistrationStatus.APPROVED
                || employee.getAccountStatus() != AccountStatus.ACTIVE) {
            return;
        }

        String securityCode = securityCodeGenerator.generateSecurityCode();

        String hashedCode = passwordEncoder.encode(securityCode);

        long expiresAt = Instant.now()
                .plusSeconds(securityCodeExpiryMinutes * 60)
                .toEpochMilli();

        employee.setSecurityCode(hashedCode + ":" + expiresAt);

        employeeRepository.saveAndFlush(employee);

        emailService.sendSecurityCode(email, securityCode);
    }

    @Transactional(readOnly = true)
    public void verifySecurityCode(VerifySecurityCodeRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Employee employee = employeeRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new BadRequestException("Invalid security code"));

        validateEmployeeAccount(employee);

        validateSecurityCode(employee, request.getSecurityCode());
    }

    @Transactional(readOnly = true)
    public RefreshTokenResponse refreshToken(RefreshTokenRequest request) {

        String refreshToken = request.getRefreshToken().trim();

        try {

            UUID employeeId = jwtService.extractEmployeeId(refreshToken);

            Employee employee = employeeRepository
                    .findByIdAndIsDeletedFalse(employeeId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.UNAUTHORIZED,
                                    "Invalid refresh token"));

            if (!jwtService.isRefreshTokenValid(refreshToken, employee)) {

                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid or expired refresh token");
            }

            validateEmployeeAccount(employee);

            String accessToken = jwtService.generateAccessToken(employee);

            return new RefreshTokenResponse(accessToken, "Bearer");

        } catch (JwtException | IllegalArgumentException ex) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or expired refresh token");
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Employee employee = employeeRepository
                .findByEmailForPasswordReset(email)
                .orElseThrow(() ->
                        new BadRequestException("Invalid security code"));

        validateEmployeeAccount(employee);

        validateSecurityCode(employee, request.getSecurityCode());

        validatePassword(request.getNewPassword());

        employee.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        employee.setSecurityCode(null);

        employeeRepository.saveAndFlush(employee);
    }

    private void validateSecurityCode(Employee employee, String securityCode) {

        String storedCode = employee.getSecurityCode();

        if (storedCode == null || storedCode.isBlank()) {
            throw new BadRequestException("Invalid security code");
        }

        String[] parts = storedCode.split(":");

        if (parts.length != 2) {
            throw new BadRequestException("Invalid security code");
        }

        String hashedCode = parts[0];
        long expiresAt;

        try {
            expiresAt = Long.parseLong(parts[1]);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid security code");
        }

        if (Instant.now().toEpochMilli() >= expiresAt
                || !passwordEncoder.matches(securityCode, hashedCode)) {

            throw new BadRequestException("Invalid security code");
        }
    }
}