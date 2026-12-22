package com.example.discovery.registry;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.discovery.config.DiscoveryProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InstanceRegistryTest {

    @Test
    void anInstanceThatStopsRegisteringIsForgotten() {
        InstanceRegistry registry = new InstanceRegistry(
                new DiscoveryProperties("user", "password", Duration.ofSeconds(90), null));
        registry.register(new ServiceInstance("authority", "auth-1", "http://auth-host:8080", "UP", Map.of()));

        assertThat(registry.read(Instant.now().plusSeconds(80)).instances()).hasSize(1);
        assertThat(registry.read(Instant.now().plusSeconds(100)).instances()).isEmpty();
        assertThat(registry.read().instances()).isEmpty();
    }
}
