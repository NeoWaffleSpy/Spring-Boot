package com.example.discovery.config;

import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under {@code discovery.*} in application.yml.
 *
 * @param expiry how long an instance stays listed without registering again
 */
@Validated
@ConfigurationProperties(prefix = "discovery")
public record DiscoveryProperties(
        @NotBlank String username,
        @NotBlank String password,
        @DefaultValue("90s") Duration expiry,
        @DefaultValue Sharing sharing) {

    /**
     * @param url           where the registry is sent; not set means it is not sent
     * @param authorization Authorization header of the receiver, optional
     * @param interval      time between two sends
     */
    public record Sharing(URI url, String authorization, @DefaultValue("30s") Duration interval) {}
}
