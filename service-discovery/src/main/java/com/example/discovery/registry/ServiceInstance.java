package com.example.discovery.registry;

import java.util.Map;

/** One running instance of a module. */
public record ServiceInstance(
        String service,
        String instanceId,
        String url,
        String status,
        Map<String, String> metadata) {}
