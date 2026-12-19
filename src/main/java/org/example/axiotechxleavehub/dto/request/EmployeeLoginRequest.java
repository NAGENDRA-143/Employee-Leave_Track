package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmployeeLoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 150)
    @Pattern(
            regexp = "(?i)^[^@]+@axiotechx\\.com$",
            message = "Email must belong to @axiotechx.com"
    )
    private String email;

    @NotBlank(message = "Password is required")
    private String password;
}