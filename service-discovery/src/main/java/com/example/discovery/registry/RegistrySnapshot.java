package com.example.discovery.registry;

import java.time.Instant;
import java.util.List;

/** Everything registered at a given time: the format shared with other discoveries. */
public record RegistrySnapshot(Instant takenAt, List<ServiceInstance> instances) {}
