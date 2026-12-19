package org.example.axiotechxleavehub.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;
import org.example.axiotechxleavehub.enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class EmployeeResponse {

    private UUID id;

    private String firstName;

    private String lastName;

    private String mobileNumber;

    private String email;

    private Department department;

    private String designation;

    private Gender gender;

    private LocalDate dateOfBirth;

    private LocalDate joiningDate;

    private EmploymentType employmentType;

    private String employeeCode;

    private String company;

    private Role role;

    private UUID managerId;

    private String profileImageUrl;

    private LocalDate exitDate;

    private RegistrationStatus registrationStatus;

    private AccountStatus accountStatus;

    @JsonProperty("isDeleted")
    private boolean isDeleted;

    private LocalDateTime lastLoginAt;

    private String rejectionReason;

    private UUID approvedBy;

    private LocalDateTime approvedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}