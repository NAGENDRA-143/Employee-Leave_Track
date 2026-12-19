package org.example.axiotechxleavehub.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.example.axiotechxleavehub.dto.ApiResponse;
import org.example.axiotechxleavehub.dto.request.*;
import org.example.axiotechxleavehub.dto.response.*;
import org.example.axiotechxleavehub.service.AuthService;

import org.example.axiotechxleavehub.service.Msg91WidgetService;
import org.example.axiotechxleavehub.service.OtpAuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final OtpAuthService otpAuthService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<EmployeeRegistrationResponse>> registerEmployee(
            @Valid @RequestBody EmployeeRegistrationRequest request) {

        EmployeeRegistrationResponse response =
                authService.registerEmployee(request);

        ApiResponse<EmployeeRegistrationResponse> apiResponse =
                ApiResponse.success(response, "Registration successful");

        apiResponse.setCode(HttpStatus.CREATED.value());

        return new ResponseEntity<>(
                apiResponse,
                HttpStatus.CREATED
        );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<EmployeeLoginResponse>> login(
            @Valid @RequestBody EmployeeLoginRequest request) {

        EmployeeLoginResponse response = authService.login(request);

        return new ResponseEntity<>(
                ApiResponse.success(response, "Login successful"),
                HttpStatus.OK
        );
    }

    @PutMapping("/{employeeId}/approval")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeApprovalResponse>> approveEmployee(
            @PathVariable UUID employeeId,
            @Valid @RequestBody EmployeeApprovalRequest request) {

        EmployeeApprovalResponse response = authService.approveEmployee(employeeId, request);

        return new ResponseEntity<>(
                ApiResponse.success(response, "Employee registration status updated successfully"),
                HttpStatus.OK);
    }

    @GetMapping("/reporting-managers")
    public ResponseEntity<ApiResponse<List<ReportingManagerResponse>>> getReportingManagers() {

        List<ReportingManagerResponse> response = authService.getReportingManagers();

        return new ResponseEntity<>(
                ApiResponse.success(response, "Reporting managers fetched successfully"),
                HttpStatus.OK
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<RefreshTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        RefreshTokenResponse response = authService.refreshToken(request);

        return new ResponseEntity<>(
                ApiResponse.success(
                        response,
                        "Access token refreshed successfully"),
                HttpStatus.OK);
    }

    @PutMapping("/change-password")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {

        authService.changePassword(request);

        return ResponseEntity.ok(
                ApiResponse.success(null, "Password changed successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        authService.forgotPassword(request);

        return new ResponseEntity<>(
                ApiResponse.success(null,
                        "If the email is registered, a security code will be sent"),
                HttpStatus.OK);
    }

    @PostMapping("/verify-security-code")
    public ResponseEntity<ApiResponse<Void>> verifySecurityCode(
            @Valid @RequestBody VerifySecurityCodeRequest request) {

        authService.verifySecurityCode(request);

        return new ResponseEntity<>(
                ApiResponse.success(null,
                        "Security code verified successfully"),
                HttpStatus.OK);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        authService.resetPassword(request);

        return new ResponseEntity<>(
                ApiResponse.success(null,
                        "Password reset successfully"),
                HttpStatus.OK);
    }

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendOtp(
            @RequestBody Map<String, String> request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        otpAuthService.sendLoginOtp(
                                request.get("mobileNumber")),
                        "OTP sent successfully"));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<EmployeeLoginResponse>> verifyOtp(
            @RequestBody Map<String, String> request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        otpAuthService.verifyLoginOtp(
                                request.get("mobileNumber"),
                                request.get("otp"),
                                request.get("reqId")),
                        "Mobile login successful"));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> resendOtp(
            @RequestBody Map<String, String> request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        otpAuthService.resendLoginOtp(
                                request.get("mobileNumber"),
                                request.get("reqId"),
                                request.get("retryChannel")),
                        "OTP resent successfully"));
    }
}