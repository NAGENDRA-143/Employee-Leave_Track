package org.example.axiotechxleavehub.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SecurityCodeGenerator {

    private static final int MIN_CODE = 100000;
    private static final int MAX_CODE = 999999;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSecurityCode() {

        int code = MIN_CODE
                + secureRandom.nextInt(MAX_CODE - MIN_CODE + 1);

        return String.valueOf(code);
    }
}