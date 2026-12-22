package com.example.discovery.registry;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets another discovery read the registry, whatever its technology. */
@RestController
public class RegistryController {

    private final RegistryReader reader;

    public RegistryController(RegistryReader reader) {
        this.reader = reader;
    }

    @GetMapping("/api/v1/registry")
    public RegistrySnapshot registry() {
        return reader.read();
    }
}
