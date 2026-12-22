package com.example.demo.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.client.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.commons.util.UtilAutoConfiguration;

/** The client against a small local server that stands for service-discovery. */
class RegistryClientTest {

    private static final String REGISTRY = """
            {"takenAt": "2026-01-01T00:00:00Z", "instances": [
              {"service": "billing", "instanceId": "b-1", "url": "https://billing-host:8443", "status": "UP",
               "metadata": {"context-path": "/billing"}}]}""";

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private HttpServer server;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " " + body);
            boolean read = exchange.getRequestMethod().equals("GET");
            byte[] answer = REGISTRY.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(read ? 200 : 204, read ? answer.length : -1);
            if (read) {
                exchange.getResponseBody().write(answer);
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ApplicationContextRunner module() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                        HttpMessageConvertersAutoConfiguration.class, RestClientAutoConfiguration.class,
                        UtilAutoConfiguration.class))
                .withUserConfiguration(DiscoveryConfig.class)
                .withPropertyValues("discovery.enabled=true", "discovery.interval=1h",
                        "discovery.url=http://localhost:" + server.getAddress().getPort(),
                        "discovery.username=user", "discovery.password=pass",
                        "discovery.instance-url=http://auth-host:8080",
                        "spring.application.name=authority", "server.servlet.context-path=/authority",
                        "local.server.port=8080");
    }

    @Test
    void registersFindsOtherModulesAndDeregistersWhenStopping() {
        module().run(context -> {
            context.getBean(RegistryClient.class).refresh();

            assertThat(requests).anySatisfy(request -> assertThat(request)
                    .startsWith("PUT /api/v1/registry/authority/")
                    .contains("Basic dXNlcjpwYXNz", "\"url\":\"http://auth-host:8080\"",
                            "\"context-path\":\"/authority\""));
            DiscoveryClient client = context.getBean(DiscoveryClient.class);
            assertThat(client.getServices()).containsExactly("billing");
            assertThat(client.getInstances("billing")).singleElement().satisfies(instance -> {
                assertThat(instance.getUri()).isEqualTo(URI.create("https://billing-host:8443"));
                assertThat(instance.getMetadata()).containsEntry("context-path", "/billing");
            });
        });
        assertThat(requests).last().asString().startsWith("DELETE /api/v1/registry/authority/");
    }

    @Test
    void keepsTheLastKnownModulesWhileServiceDiscoveryIsDown() {
        module().run(context -> {
            RegistryClient client = context.getBean(RegistryClient.class);
            client.refresh();
            server.stop(0);

            client.refresh();

            assertThat(client.getInstances("billing")).hasSize(1);
        });
    }

    @Test
    void canBeTurnedOff() {
        module().withPropertyValues("discovery.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(RegistryClient.class));
        assertThat(requests).isEmpty();
    }
}
