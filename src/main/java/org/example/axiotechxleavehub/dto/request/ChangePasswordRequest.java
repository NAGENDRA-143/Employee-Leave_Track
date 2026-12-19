package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequest {

    @NotBlank(message = "Current password is required")
    @Pattern(
            regexp = "(?U)^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])(?!.*\\s).{8,72}$",
            message = "Password must contain at least one uppercase letter (A-Z, e.g. K), one lowercase letter (a-z, e.g. k), one digit (0-9, e.g. 5), one special character (e.g. @, #, $), and must not contain spaces. Minimum 8 and maximum 72 characters."
    )
    private String currentPassword;

    @NotBlank(message = "New password is required")
    @Pattern(
            regexp = "(?U)^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])(?!.*\\s).{8,72}$",
            message = "Password must contain at least one uppercase letter (A-Z, e.g. K), one lowercase letter (a-z, e.g. k), one digit (0-9, e.g. 5), one special character (e.g. @, #, $), and must not contain spaces. Minimum 8 and maximum 72 characters."
    )
    private String newPassword;
}