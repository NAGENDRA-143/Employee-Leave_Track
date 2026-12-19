package org.example.axiotechxleavehub.dto.response;


import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeLoginResponse {

    private String accessToken;

    private String refreshToken;

    private String tokenType;

    private EmployeeResponse employee;
}