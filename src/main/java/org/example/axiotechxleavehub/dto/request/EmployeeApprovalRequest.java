package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import org.example.axiotechxleavehub.enums.RegistrationStatus;

@Getter
@Setter
public class EmployeeApprovalRequest {

    @NotNull(message = "Registration status is required")
    private RegistrationStatus registrationStatus;

    @Size(max = 300,
            message = "Rejection reason must not exceed 500 characters")
    private String rejectionReason;
}
