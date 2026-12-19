package org.example.axiotechxleavehub.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
@Slf4j
public class Msg91WidgetConfig {

    @Value("${msg91.widget.base-url}")
    private String baseUrl;

    @Value("${msg91.widget.id}")
    private String widgetId;

    @Value("${msg91.widget.token-auth}")
    private String tokenAuth;

    @PostConstruct
    public void validateConfig() {

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(
                    "MSG91 Widget Base URL is not configured");
        }

        if (widgetId == null || widgetId.isBlank()) {
            throw new IllegalStateException(
                    "MSG91 Widget ID is not configured");
        }

        if (tokenAuth == null || tokenAuth.isBlank()) {
            throw new IllegalStateException(
                    "MSG91 Widget Token Auth is not configured");
        }

        log.info("MSG91 Widget configuration loaded successfully");
    }
}