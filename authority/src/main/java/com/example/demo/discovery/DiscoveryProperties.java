package com.example.demo.discovery;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code discovery.*} in application.yml.
 *
 * @param url         address of service-discovery
 * @param instanceUrl address other modules reach this one at; not set means this machine's name and port
 */
@ConfigurationProperties(prefix = "discovery")
public record DiscoveryProperties(URI url, String username, String password, String instanceUrl) {}
