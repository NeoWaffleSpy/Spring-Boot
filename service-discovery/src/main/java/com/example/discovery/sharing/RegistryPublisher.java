package com.example.discovery.sharing;

import com.example.discovery.registry.RegistrySnapshot;

/**
 * Sends the registry to another discovery. To support a new one (Consul, Kubernetes...), add a bean
 * that implements this: {@link RegistrySharing} calls every publisher it finds.
 */
public interface RegistryPublisher {

    /** Gets the full registry each time, so a missed call is made up for by the next one. */
    void publish(RegistrySnapshot snapshot);
}
