package com.warranty.api_gateway.service;

import com.warranty.contracts.domain.UserAccount;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserServiceIntegrationTest {
    @Test
    void loadsEngineerId() throws Exception {
        UUID engineerId = UUID.randomUUID();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/users/by-username/engineer", exchange -> {
            try (exchange) {
                byte[] json = """
                        {"username":"engineer","role":"ENGINEER","engineerId":"%s","engineer":null}
                        """.formatted(engineerId).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, json.length);
                exchange.getResponseBody().write(json);
            }
        });
        server.start();
        try {
            UserService service = new UserService("http://127.0.0.1:" + server.getAddress().getPort());
            UserAccount account = service.getByUsername("engineer");
            assertThat(account.getEngineerId()).isEqualTo(engineerId);
        } finally {
            server.stop(0);
        }
    }
}
