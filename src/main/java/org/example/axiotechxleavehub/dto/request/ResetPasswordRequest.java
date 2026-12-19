package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    private String email;

    @NotBlank(message = "Security code is required")
    @Pattern(regexp = "^[1-9][0-9]{5}$",
            message = "Invalid security code")
    private String securityCode;

    @NotBlank(message = "New password is required")
    @Pattern(
            regexp = "(?U)^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])(?!.*\\s).{8,72}$",
            message = "Password must contain at least one uppercase letter (A-Z, e.g. K), one lowercase letter (a-z, e.g. k), one digit (0-9, e.g. 5), one special character (e.g. @, #, $), and must not contain spaces. Minimum 8 and maximum 72 characters."
    )
    private String newPassword;
}