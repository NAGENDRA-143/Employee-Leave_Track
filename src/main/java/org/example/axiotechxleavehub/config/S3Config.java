package org.example.axiotechxleavehub.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;

@Configuration
@RequiredArgsConstructor
public class S3Config {

    private final S3ConfigProperties s3ConfigProperties;

    @Bean
    public S3Client s3Client() {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(s3ConfigProperties.getRegion()));

        if (s3ConfigProperties.getAccessKeyId() != null
                && !s3ConfigProperties.getAccessKeyId().isBlank()
                && s3ConfigProperties.getSecretAccessKey() != null
                && !s3ConfigProperties.getSecretAccessKey().isBlank()) {

            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(
                            s3ConfigProperties.getAccessKeyId(),
                            s3ConfigProperties.getSecretAccessKey()
                    )
            ));
        }

        if (s3ConfigProperties.getEndpoint() != null
                && !s3ConfigProperties.getEndpoint().isBlank()) {

            builder.endpointOverride(
                    URI.create(s3ConfigProperties.getEndpoint())
            );

            builder.forcePathStyle(
                    s3ConfigProperties.isPathStyleAccessEnabled()
            );
        }

        return builder.build();
    }
}