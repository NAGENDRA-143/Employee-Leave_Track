package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.example.axiotechxleavehub.enums.Department;
import org.example.axiotechxleavehub.enums.EmploymentType;
import org.example.axiotechxleavehub.enums.Gender;
import org.example.axiotechxleavehub.enums.Role;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class EmployeeRegistrationRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(
            regexp = "^[6-9][0-9]{9}$",
            message = "Mobile number must start with 6, 7, 8 or 9 and contain exactly 10 digits"
    )
    private String mobileNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 150)
    @Pattern(regexp = "(?i)^[^@]+@axiotechx\\.com$",
            message = "Email must belong to @axiotechx.com")
    private String email;

    @NotNull(message = "Department is required")
    private Department department;

    @NotBlank(message = "Designation is required")
    @Size(max = 50, message = "Designation must not exceed 50 characters")
    private String designation;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72,
            message = "Password must contain between 8 and 72 characters")
    @Pattern(
            regexp = "(?U)^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])(?!.*\\s).{8,72}$",
            message = "Password must contain at least one uppercase letter (A-Z, e.g. K), one lowercase letter (a-z, e.g. k), one digit (0-9, e.g. 5), one special character (e.g. @, #, $), and must not contain spaces. Minimum 8 and maximum 72 characters."
    )
    private String password;

    @NotNull(message = "Gender is required")
    private Gender gender;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    @NotNull(message = "Role is required")
    private Role role=Role.EMPLOYEE;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType;

    private UUID managerId;
}