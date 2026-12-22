package com.example.demo.discovery;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Keeps this module listed in service-discovery, and finds the other ones: inject Spring Cloud's
 * {@link DiscoveryClient} and call {@code getInstances("name")}.
 */
public class RegistryClient implements DiscoveryClient {

    private static final Logger log = LoggerFactory.getLogger(RegistryClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final String INSTANCE = "/api/v1/registry/{service}/{instanceId}";

    private record Registration(String url, Map<String, String> metadata) {}

    private record Snapshot(List<Instance> instances) {}

    private record Instance(String service, String instanceId, URI url, Map<String, String> metadata) {}

    private final RestClient client;
    private final DiscoveryProperties properties;
    private final Environment environment;
    private final InetUtils network;

    /** Last list received: still usable while service-discovery is down. */
    private volatile List<ServiceInstance> known = List.of();

    public RegistryClient(RestClient.Builder builder, DiscoveryProperties properties,
                          Environment environment, InetUtils network) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(TIMEOUT).build());
        requests.setReadTimeout(TIMEOUT);
        this.client = builder.requestFactory(requests)
                .baseUrl(properties.url().toString())
                .defaultHeaders(headers -> headers.setBasicAuth(properties.username(), properties.password()))
                .build();
        this.properties = properties;
        this.environment = environment;
        this.network = network;
    }

    /** Registers (again, so as not to expire) and refreshes the list of the other modules. */
    @Scheduled(fixedDelayString = "${discovery.interval:30s}")
    public void refresh() {
        try {
            String contextPath = environment.getProperty("server.servlet.context-path", "");
            client.put().uri(INSTANCE, service(), instanceId())
                    .body(new Registration(url(), Map.of("context-path", contextPath)))
                    .retrieve().toBodilessEntity();
            known = client.get().uri("/api/v1/registry").retrieve().body(Snapshot.class).instances().stream()
                    .map(RegistryClient::toServiceInstance)
                    .toList();
        } catch (RestClientException e) {
            log.warn("service-discovery is not available, will try again: {}", e.getMessage());
        }
    }

    /** Before the module stops answering, so that the others stop calling it. */
    @EventListener(ContextClosedEvent.class)
    public void deregister() {
        try {
            client.delete().uri(INSTANCE, service(), instanceId()).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Could not deregister, service-discovery will forget this module by itself: {}", e.getMessage());
        }
    }

    @Override
    public List<ServiceInstance> getInstances(String service) {
        return known.stream().filter(instance -> instance.getServiceId().equalsIgnoreCase(service)).toList();
    }

    @Override
    public List<String> getServices() {
        return known.stream().map(ServiceInstance::getServiceId).distinct().toList();
    }

    @Override
    public String description() {
        return "service-discovery";
    }

    private static ServiceInstance toServiceInstance(Instance instance) {
        DefaultServiceInstance result = new DefaultServiceInstance(
                instance.instanceId(), instance.service(), null, 0, false, instance.metadata());
        result.setUri(instance.url());
        return result;
    }

    private String service() {
        return environment.getRequiredProperty("spring.application.name");
    }

    private String instanceId() {
        return hostname() + ":" + port();
    }

    private String url() {
        return StringUtils.hasText(properties.instanceUrl())
                ? properties.instanceUrl()
                : "http://" + hostname() + ":" + port();
    }

    private String hostname() {
        return network.findFirstNonLoopbackHostInfo().getHostname();
    }

    /** The port really in use, known once the web server has started. */
    private String port() {
        return environment.getRequiredProperty("local.server.port");
    }
}
