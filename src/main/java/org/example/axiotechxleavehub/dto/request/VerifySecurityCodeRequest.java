package org.example.axiotechxleavehub.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifySecurityCodeRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    private String email;

    @NotBlank(message = "Security code is required")
    @Pattern(regexp = "^[1-9][0-9]{5}$",
            message = "Invalid security code")
    private String securityCode;
}