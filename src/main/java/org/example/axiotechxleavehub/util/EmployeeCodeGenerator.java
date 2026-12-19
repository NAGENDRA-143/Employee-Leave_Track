package org.example.axiotechxleavehub.util;

import lombok.RequiredArgsConstructor;
import org.example.axiotechxleavehub.repository.EmployeeRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmployeeCodeGenerator {

    private static final String EMP_CODE_PREFIX = "AX";
    private static final int EMP_CODE_LENGTH = 5;

    private final EmployeeRepository employeeRepository;

    public String generateEmployeeCode() {

        Long sequence = employeeRepository.getNextEmployeeCodeSequence();

        return EMP_CODE_PREFIX + String.format(
                "%0" + EMP_CODE_LENGTH + "d", sequence);
    }
}