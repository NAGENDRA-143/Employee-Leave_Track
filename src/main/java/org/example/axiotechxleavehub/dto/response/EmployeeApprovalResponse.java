package org.example.axiotechxleavehub.dto.response;

import lombok.Getter;
import lombok.Setter;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.RegistrationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class EmployeeApprovalResponse {

    private UUID id;
    private RegistrationStatus registrationStatus;
    private AccountStatus accountStatus;
    private String rejectionReason;
    private UUID approvedBy;
    private LocalDateTime approvedAt;
}