package com.example.discovery.registry;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Where modules register, and where modules and other discoveries read the registry. */
@RestController
@RequestMapping("/api/v1/registry")
public class RegistryController {

    private final InstanceRegistry registry;

    public RegistryController(InstanceRegistry registry) {
        this.registry = registry;
    }

    @GetMapping
    public RegistrySnapshot read() {
        return registry.read();
    }

    /** Called at startup, then regularly to stay listed: see {@code discovery.expiry}. */
    @PutMapping("/{service}/{instanceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@PathVariable String service, @PathVariable String instanceId,
                         @Valid @RequestBody Registration registration) {
        Map<String, String> metadata = registration.metadata() == null ? Map.of() : registration.metadata();
        // Only live instances are listed, hence always UP; kept for the discoveries that expect a status
        registry.register(new ServiceInstance(service, instanceId, registration.url(), "UP", metadata));
    }

    /** Called when a module stops, so that it disappears without waiting for the expiry. */
    @DeleteMapping("/{service}/{instanceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deregister(@PathVariable String service, @PathVariable String instanceId) {
        registry.deregister(service, instanceId);
    }
}
