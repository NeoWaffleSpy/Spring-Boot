package com.example.discovery.registry;

import com.netflix.appinfo.InstanceInfo;
import com.netflix.appinfo.InstanceInfo.PortType;
import com.netflix.eureka.registry.PeerAwareInstanceRegistry;
import java.time.Instant;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Reads the Eureka registry into the neutral format. The only class that knows both. */
@Component
public class RegistryReader {

    private final PeerAwareInstanceRegistry registry;

    public RegistryReader(PeerAwareInstanceRegistry registry) {
        this.registry = registry;
    }

    public RegistrySnapshot read() {
        return new RegistrySnapshot(Instant.now(), registry.getSortedApplications().stream()
                .flatMap(application -> application.getInstances().stream())
                .map(RegistryReader::toServiceInstance)
                .toList());
    }

    private static ServiceInstance toServiceInstance(InstanceInfo info) {
        boolean secure = info.isPortEnabled(PortType.SECURE);
        String url = secure
                ? "https://" + info.getHostName() + ":" + info.getSecurePort()
                : "http://" + info.getHostName() + ":" + info.getPort();
        return new ServiceInstance(
                // Eureka upper-cases names; modules are looked up by their spring.application.name
                info.getAppName().toLowerCase(Locale.ROOT),
                info.getInstanceId(),
                url,
                info.getStatus().name(),
                info.getMetadata());
    }
}
