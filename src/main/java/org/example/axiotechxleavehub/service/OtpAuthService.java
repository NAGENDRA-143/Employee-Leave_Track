package org.example.axiotechxleavehub.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.example.axiotechxleavehub.config.JwtService;
import org.example.axiotechxleavehub.dto.response.EmployeeLoginResponse;
import org.example.axiotechxleavehub.entity.Employee;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.exception.BadRequestException;
import org.example.axiotechxleavehub.mapper.EmployeeMapper;
import org.example.axiotechxleavehub.repository.EmployeeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpAuthService {

    private final Msg91WidgetService msg91WidgetService;
    private final EmployeeRepository employeeRepository;
    private final JwtService jwtService;
    private final EmployeeMapper employeeMapper;

    // 1. Send OTP
    public Map<String, Object> sendLoginOtp(String mobileNumber) {

        String mobile = normalizeMobile(mobileNumber);

        Employee employee = employeeRepository
                .findByMobileNumber(mobile)
                .orElseThrow(() ->
                        new BadRequestException("Employee not found"));

        validateEmployeeAccount(employee);

        return msg91WidgetService.sendOtp(mobile);
    }

    // 2. Verify OTP and Login
    @Transactional
    public EmployeeLoginResponse verifyLoginOtp(
            String mobileNumber,
            String otp,
            String reqId) {

        String mobile = normalizeMobile(mobileNumber);

        // Verify through MSG91
        Map<String, Object> verification =
                msg91WidgetService.verifyOtp(mobile, otp, reqId);

        // Check verification result
        if (!"success".equalsIgnoreCase(
                String.valueOf(verification.get("type")))) {

            throw new BadRequestException("OTP verification failed");
        }

        // Fetch employee
        Employee employee = employeeRepository
                .findByMobileNumber(mobile)
                .orElseThrow(() ->
                        new BadRequestException("Employee not found"));

        // Validate employee account
        validateEmployeeAccount(employee);

        // Generate JWT tokens
        String accessToken =
                jwtService.generateAccessToken(employee);

        String refreshToken =
                jwtService.generateRefreshToken(employee);

        // Update last login
        employee.setLastLoginAt(LocalDateTime.now());

        employeeRepository.save(employee);

        // Prepare response
        EmployeeLoginResponse response =
                new EmployeeLoginResponse();

        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTokenType("Bearer");

        response.setEmployee(
                employeeMapper.toEmployeeResponse(employee));

        return response;
    }

    // 3. Resend OTP
    public Map<String, Object> resendLoginOtp(
            String mobileNumber,
            String reqId,
            String retryChannel) {

        String mobile = normalizeMobile(mobileNumber);

        Employee employee = employeeRepository
                .findByMobileNumber(mobile)
                .orElseThrow(() ->
                        new BadRequestException("Employee not found"));

        validateEmployeeAccount(employee);

        return msg91WidgetService.resendOtp(reqId, retryChannel);
    }

    // 4. Employee validation
    private void validateEmployeeAccount(Employee employee) {

        if (employee.isDeleted()) {
            throw new BadRequestException("Employee is deleted");
        }

        if (employee.getRegistrationStatus()
                != RegistrationStatus.APPROVED) {
            throw new BadRequestException("Employee registration is not approved");
        }

        if (employee.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Employee account is not active");
        }
    }

    // 5. Normalize mobile number
    private String normalizeMobile(String mobileNumber) {

        if (mobileNumber == null || mobileNumber.isBlank()) {
            throw new BadRequestException("Mobile number is required");
        }

        String digits = mobileNumber.replaceAll("[^0-9]", "");

        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }

        if (!digits.matches("^[6-9][0-9]{9}$")) {
            throw new BadRequestException("Invalid mobile number");
        }

        return digits;
    }
}