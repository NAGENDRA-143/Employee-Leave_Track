
package org.example.axiotechxleavehub.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.example.axiotechxleavehub.config.Msg91WidgetConfig;
import org.example.axiotechxleavehub.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.HashMap;
import java.util.Map;


@Service
@RequiredArgsConstructor
@Slf4j
public class Msg91WidgetService {

    private final Msg91WidgetConfig config;
    private final WebClient.Builder webClientBuilder;

    private WebClient getWebClient() {
        return webClientBuilder
                .baseUrl(config.getBaseUrl())
                .build();
    }

    // Send OTP
    public Map<String, Object> sendOtp(String mobileNumber) {

        String identifier = toMsg91Identifier(mobileNumber);

        Map<String, Object> body = new HashMap<>();
        body.put("widgetId", config.getWidgetId());
        body.put("tokenAuth", config.getTokenAuth());
        body.put("identifier", identifier);

        return callMsg91("/sendOtp", body);
    }

    // Verify OTP
    public Map<String, Object> verifyOtp(
            String mobileNumber,
            String otp,
            String reqId) {

        String identifier = toMsg91Identifier(mobileNumber);

        Map<String, Object> body = new HashMap<>();
        body.put("widgetId", config.getWidgetId());
        body.put("tokenAuth", config.getTokenAuth());
        body.put("identifier", identifier);
        body.put("otp", otp);
        body.put("reqId", reqId);

        return callMsg91("/verifyOtp", body);
    }

    // Resend OTP
    public Map<String, Object> resendOtp(
            String reqId,
            String retryChannel) {

        Map<String, Object> body = new HashMap<>();
        body.put("widgetId", config.getWidgetId());
        body.put("tokenAuth", config.getTokenAuth());
        body.put("reqId", reqId);

        if (retryChannel != null && !retryChannel.isBlank()) {
            body.put("retryChannel", retryChannel);
        }

        return callMsg91("/retryOtp", body);
    }


    private Map<String, Object> callMsg91(
            String endpoint,
            Map<String, Object> body) {

        try {
            Map<String, Object> response = getWebClient()
                    .post()
                    .uri(endpoint)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response == null) {
                log.error("MSG91 returned an empty response for {}", endpoint);
                throw new BadRequestException("MSG91 returned empty response");
            }

            String type = String.valueOf(response.get("type"));

            if (!"success".equalsIgnoreCase(type)) {

                log.error(
                        "MSG91 API failed. Endpoint: {}, Type: {}, Code: {}, Message: {}",
                        endpoint,
                        type,
                        response.get("code"),
                        response.get("message")
                );

                throw new BadRequestException("MSG91 request failed");
            }

            log.info("MSG91 API successful: {}", endpoint);

            return response;

        } catch (BadRequestException ex) {
            throw ex;

        } catch (org.springframework.web.reactive.function.client.WebClientResponseException ex) {

            log.error(
                    "MSG91 HTTP error. Endpoint: {}, Status: {}, Response: {}",
                    endpoint,
                    ex.getStatusCode(),
                    ex.getResponseBodyAsString()
            );

            throw new BadRequestException("MSG91 request failed");

        } catch (Exception ex) {

            log.error("MSG91 communication error: {}", endpoint, ex);

            throw new IllegalStateException(
                    "MSG91 service is temporarily unavailable"
            );
        }
    }

    // Mobile normalization
    private String toMsg91Identifier(String mobileNumber) {

        if (mobileNumber == null || mobileNumber.isBlank()) {
            throw new BadRequestException("Mobile number is required");
        }

        String digits = mobileNumber.replaceAll("[^0-9]", "");

        if (digits.length() == 10 &&
                digits.matches("^[6-9][0-9]{9}$")) {
            return "91" + digits;
        }

        if (digits.length() == 12 && digits.startsWith("91") &&
                digits.substring(2).matches("^[6-9][0-9]{9}$")) {
            return digits;
        }

        throw new BadRequestException("Invalid mobile number");
    }
}