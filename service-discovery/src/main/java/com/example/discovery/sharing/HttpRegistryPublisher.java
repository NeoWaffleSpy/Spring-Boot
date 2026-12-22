package com.example.discovery.sharing;

import com.example.discovery.config.DiscoveryProperties;
import com.example.discovery.registry.RegistrySnapshot;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** POSTs the registry as JSON to {@code discovery.sharing.url}. */
@Component
@ConditionalOnProperty("discovery.sharing.url")
public class HttpRegistryPublisher implements RegistryPublisher {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final RestClient client;
    private final URI url;

    public HttpRegistryPublisher(RestClient.Builder builder, DiscoveryProperties properties) {
        DiscoveryProperties.Sharing sharing = properties.sharing();
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(TIMEOUT);
        requests.setReadTimeout(TIMEOUT);
        builder.requestFactory(requests);
        if (StringUtils.hasText(sharing.authorization())) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, sharing.authorization());
        }
        this.client = builder.build();
        this.url = sharing.url();
    }

    @Override
    public void publish(RegistrySnapshot snapshot) {
        client.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(snapshot).retrieve().toBodilessEntity();
    }
}
