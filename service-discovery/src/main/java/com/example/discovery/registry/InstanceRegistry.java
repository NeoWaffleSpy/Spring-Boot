package com.example.discovery.registry;

import com.example.discovery.config.DiscoveryProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * The running instances, in memory. Modules register again regularly, so the list fills itself
 * after a restart, and an instance that stops doing it is forgotten.
 */
@Component
public class InstanceRegistry {

    private record Key(String service, String instanceId) {}

    private record Entry(ServiceInstance instance, Instant lastSeen) {}

    private final Map<Key, Entry> entries = new ConcurrentHashMap<>();
    private final Duration expiry;

    public InstanceRegistry(DiscoveryProperties properties) {
        this.expiry = properties.expiry();
    }

    /** Adds the instance, or replaces it and restarts its expiry. */
    public void register(ServiceInstance instance) {
        entries.put(new Key(instance.service(), instance.instanceId()), new Entry(instance, Instant.now()));
    }

    public void deregister(String service, String instanceId) {
        entries.remove(new Key(service, instanceId));
    }

    public RegistrySnapshot read() {
        return read(Instant.now());
    }

    RegistrySnapshot read(Instant now) {
        entries.values().removeIf(entry -> entry.lastSeen().plus(expiry).isBefore(now));
        return new RegistrySnapshot(now, entries.values().stream()
                .map(Entry::instance)
                .sorted(Comparator.comparing(ServiceInstance::service).thenComparing(ServiceInstance::instanceId))
                .toList());
    }
}
