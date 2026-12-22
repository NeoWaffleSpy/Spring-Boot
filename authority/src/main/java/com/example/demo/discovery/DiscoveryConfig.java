package com.example.demo.discovery;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Set {@code discovery.enabled} to false to run without service-discovery. */
@Configuration
@ConditionalOnProperty("discovery.enabled")
@EnableScheduling
@EnableConfigurationProperties(DiscoveryProperties.class)
@Import(RegistryClient.class)
public class DiscoveryConfig {}
