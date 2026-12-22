package com.example.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.discovery.sharing.RegistryPublisher;
import com.example.discovery.sharing.RegistrySharing;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The real registry over HTTP, sharing with a small local server that stands for the other discovery. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "discovery.password=test-password",
        "discovery.sharing.authorization=Bearer other-discovery",
        "discovery.sharing.interval=1h"})
class ServiceDiscoveryTest {

    private static final AtomicReference<String> RECEIVED = new AtomicReference<>();
    private static final AtomicReference<String> AUTHORIZATION = new AtomicReference<>();
    private static final HttpServer OTHER_DISCOVERY = startOtherDiscovery();

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private RegistrySharing sharing;

    @DynamicPropertySource
    static void sharingUrl(DynamicPropertyRegistry properties) {
        properties.add("discovery.sharing.url",
                () -> "http://localhost:" + OTHER_DISCOVERY.getAddress().getPort() + "/services");
    }

    @AfterAll
    static void stopOtherDiscovery() {
        OTHER_DISCOVERY.stop(0);
    }

    @Test
    void registeringAndReadingNeedTheAccount() {
        assertThat(http.getForEntity("/api/v1/registry", String.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity("/eureka/apps/AUTHORITY", registration(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void aRegisteredModuleIsReadableAndSharedEvenIfAnotherPublisherFails() {
        TestRestTemplate account = http.withBasicAuth("discovery", "test-password");
        assertThat(account.postForEntity("/eureka/apps/AUTHORITY", registration(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(account.getForObject("/api/v1/registry", String.class)).contains(
                "\"service\":\"authority\"", "\"url\":\"http://auth-host:8080\"", "\"status\":\"UP\"",
                "\"context-path\":\"/authority\"");

        sharing.share();
        assertThat(RECEIVED.get()).contains("\"service\":\"authority\"", "\"url\":\"http://auth-host:8080\"");
        assertThat(AUTHORIZATION.get()).isEqualTo("Bearer other-discovery");
    }

    private static HttpEntity<String> registration() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>("""
                {"instance": {
                  "instanceId": "auth-1", "app": "AUTHORITY", "hostName": "auth-host", "ipAddr": "10.0.0.1",
                  "vipAddress": "authority", "status": "UP",
                  "port": {"$": 8080, "@enabled": "true"}, "securePort": {"$": 443, "@enabled": "false"},
                  "dataCenterInfo": {
                    "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo", "name": "MyOwn"},
                  "metadata": {"context-path": "/authority"}
                }}""", headers);
    }

    private static HttpServer startOtherDiscovery() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/services", exchange -> {
                AUTHORIZATION.set(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));
                RECEIVED.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @TestConfiguration
    static class FailingPublisher {

        @Bean
        @Order(0)
        RegistryPublisher failing() {
            return snapshot -> {
                throw new IllegalStateException("unreachable");
            };
        }
    }
}
