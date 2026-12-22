package com.example.discovery.registry;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

/**
 * What a module sends to register.
 *
 * @param url      where other modules reach it, e.g. http://host:8080
 * @param metadata anything else worth knowing, optional
 */
public record Registration(
        @NotNull @Pattern(regexp = "https?://[^/\\s]+\\S*") String url,
        Map<String, String> metadata) {}
