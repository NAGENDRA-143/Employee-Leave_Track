package org.example.axiotechxleavehub.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Properties;

@Service
public class EmailService {

    @Value("${azure.tenant-id}")
    private String tenantId;

    @Value("${azure.client-id}")
    private String clientId;

    @Value("${azure.client-secret}")
    private String clientSecret;

    @Value("${spring.mail.host}")
    private String smtpHost;

    @Value("${spring.mail.port}")
    private int smtpPort;

    @Value("${spring.mail.username}")
    private String smtpUser;

    @Value("${spring.mail.from}")
    private String fromEmail;

    @Value("${security.code.expiry-minutes}")
    private long securityCodeExpiryMinutes;

    private final RestClient restClient = RestClient.create();

    private String generateAccessToken() {

        String tokenUrl = "https://login.microsoftonline.com/"
                + tenantId + "/oauth2/v2.0/token";

        MultiValueMap<String, String> request =
                new LinkedMultiValueMap<>();

        request.add("client_id", clientId);
        request.add("client_secret", clientSecret);
        request.add("grant_type", "client_credentials");
        request.add("scope",
                "https://outlook.office365.com/.default");

        Map<?, ?> response = restClient.post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(request)
                .retrieve()
                .body(Map.class);

        if (response == null ||
                !(response.get("access_token") instanceof String token)
                || token.isBlank()) {

            throw new IllegalStateException(
                    "Failed to generate SMTP access token");
        }

        return token;
    }

    public void sendSecurityCode(String email, String securityCode) {

        String accessToken = generateAccessToken();

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost(smtpHost);
        mailSender.setPort(smtpPort);
        mailSender.setUsername(smtpUser);
        mailSender.setPassword(accessToken);

        Properties properties = mailSender.getJavaMailProperties();

        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.auth.mechanisms", "XOAUTH2");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.ssl.checkserveridentity", "true");
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject("Employee Leave Track | Password Reset Code");

        message.setText(
                "We received a request to reset your Employee Leave Track password. "
                        + "Enter the security code below to continue.\n\n"
                        + "Security Code: " + securityCode + "\n\n"
                        + "Valid for " + securityCodeExpiryMinutes + " minutes.\n\n"
                        + "For your security, do not share this code with anyone."
        );

        mailSender.send(message);
    }
}