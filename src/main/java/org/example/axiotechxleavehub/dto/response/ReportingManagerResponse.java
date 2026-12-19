package org.example.axiotechxleavehub.dto.response;

import lombok.Getter;
import lombok.Setter;
import org.example.axiotechxleavehub.enums.Department;

import java.util.UUID;

@Getter
@Setter
public class ReportingManagerResponse {

    private UUID id;

    private String firstName;

    private String lastName;

    private String email;

    private String employeeCode;

    private Department department;

    private String designation;
}