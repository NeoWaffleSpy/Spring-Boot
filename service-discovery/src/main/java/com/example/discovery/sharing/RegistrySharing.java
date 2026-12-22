package com.example.discovery.sharing;

import com.example.discovery.registry.InstanceRegistry;
import com.example.discovery.registry.RegistrySnapshot;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Regularly gives the registry to every {@link RegistryPublisher}; does nothing when there is none. */
@Component
public class RegistrySharing {

    private static final Logger log = LoggerFactory.getLogger(RegistrySharing.class);

    private final InstanceRegistry registry;
    private final List<RegistryPublisher> publishers;

    public RegistrySharing(InstanceRegistry registry, List<RegistryPublisher> publishers) {
        this.registry = registry;
        this.publishers = publishers;
    }

    @Scheduled(fixedDelayString = "${discovery.sharing.interval:30s}")
    public void share() {
        if (publishers.isEmpty()) {
            return;
        }
        RegistrySnapshot snapshot = registry.read();
        for (RegistryPublisher publisher : publishers) {
            try {
                publisher.publish(snapshot);
            } catch (RuntimeException e) {
                // One unreachable discovery must not stop the others, nor the next attempts
                log.warn("Could not share the registry through {}: {}",
                        publisher.getClass().getSimpleName(), e.getMessage());
            }
        }
    }
}
