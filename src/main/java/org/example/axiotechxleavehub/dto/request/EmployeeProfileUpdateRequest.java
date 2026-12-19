package org.example.axiotechxleavehub.dto.request;

import org.example.axiotechxleavehub.enums.Department;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class EmployeeProfileUpdateRequest {

    @Size(max = 100)
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "First name cannot be blank"
    )
    private String firstName;

    @Size(max = 100)
    private String lastName;

    @Pattern(
            regexp = "^[6-9][0-9]{9}$",
            message = "Mobile number must start with 6, 7, 8 or 9 and contain exactly 10 digits"
    )
    private String mobileNumber;

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    private Department department;

    @Size(max = 50)
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "Designation cannot be blank"
    )
    private String designation;

    private UUID managerId;
}