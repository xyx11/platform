package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.UriComponentsBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * OIDC 授权码 + PKCE + ID Token 校验全链路，使用本地 mock IdP。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class OidcLoginApiTest {

    private static final MockIdp IDP = MockIdp.start();

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("micro_platform")
            .withUsername("root")
            .withPassword("test");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:latest"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", MYSQL::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", MYSQL::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("flowable.async-executor-activate", () -> false);
        registry.add("file.upload.path", () -> System.getProperty("java.io.tmpdir") + "/micro-platform-test-uploads");
        registry.add("auth.oidc.enabled", () -> true);
        registry.add("auth.oidc.issuer", IDP::issuer);
        registry.add("auth.oidc.client-id", () -> "test-client");
        registry.add("auth.oidc.client-secret", () -> "test-secret");
        registry.add("auth.oidc.redirect-uri", () -> "http://localhost/auth/oidc/callback");
        registry.add("auth.oidc.frontend-callback-url", () -> "http://localhost/#/oidc-callback");
        registry.add("auth.oidc.username-claim", () -> "preferred_username");
        registry.add("auth.oidc.display-name-claim", () -> "name");
        registry.add("auth.oidc.email-claim", () -> "email");
        registry.add("auth.oidc.auto-provision", () -> true);
        registry.add("auth.oidc.default-role-code", () -> "technician");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterAll
    static void stopIdp() {
        IDP.stop();
    }

    @Test
    void completesOidcLoginAndProvisionsUser() throws Exception {
        MvcResult authorize = mockMvc.perform(get("/auth/oidc/authorize"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode authorizeData = objectMapper.readTree(authorize.getResponse().getContentAsByteArray()).path("data");
        String authorizationUrl = authorizeData.path("authorizationUrl").asText();
        Map<String, java.util.List<String>> query = UriComponentsBuilder.fromUriString(authorizationUrl)
                .build().getQueryParams();
        String state = query.get("state").get(0);
        IDP.nonce = query.get("nonce").get(0);

        MvcResult callback = mockMvc.perform(get("/auth/oidc/callback")
                        .param("code", "test-code")
                        .param("state", state))
                .andExpect(status().isFound())
                .andReturn();
        String location = callback.getResponse().getHeader("Location");
        assertTrue(location.contains("/oidc-callback?code="), location);
        String loginCode = location.substring(location.indexOf("code=") + 5);

        MvcResult exchange = mockMvc.perform(post("/auth/oidc/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + loginCode + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(exchange.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        assertEquals("oidc", body.path("data").path("authSource").asText());
        assertTrue(!body.path("data").path("accessToken").asText().isBlank());

        Long userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM sys_user WHERE username = 'oidc-alice' AND deleted = 0", Long.class);
        assertEquals("OIDC Alice", jdbcTemplate.queryForObject(
                "SELECT nickname FROM sys_user WHERE user_id = ?", String.class, userId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user_role ur INNER JOIN sys_role r ON ur.role_id = r.role_id " +
                        "WHERE ur.user_id = ? AND r.role_code = 'technician'", Integer.class, userId));
    }

    @Test
    void invalidStateIsRedirectedWithError() throws Exception {
        MvcResult callback = mockMvc.perform(get("/auth/oidc/callback")
                        .param("code", "test-code")
                        .param("state", "not-a-state"))
                .andExpect(status().isFound())
                .andReturn();
        assertTrue(callback.getResponse().getHeader("Location").contains("error=oidc_failed"));
    }

    @Test
    void oidcConfigIsPublic() throws Exception {
        MvcResult config = mockMvc.perform(get("/auth/oidc/config"))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(config.getResponse().getContentAsByteArray())
                .path("data").path("enabled").asBoolean());
    }

    /**
     * 最小 mock IdP：discovery + JWKS + token endpoint。
     */
    static class MockIdp {
        private final HttpServer server;
        private final KeyPair keyPair;
        private final RSAKey rsaKey;
        private final int port;
        volatile String nonce = "nonce";

        private MockIdp(HttpServer server, KeyPair keyPair, RSAKey rsaKey, int port) {
            this.server = server;
            this.keyPair = keyPair;
            this.rsaKey = rsaKey;
            this.port = port;
        }

        static MockIdp start() {
            try {
                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(2048);
                KeyPair keyPair = generator.generateKeyPair();
                RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                        .privateKey((RSAPrivateKey) keyPair.getPrivate())
                        .keyID("test-key")
                        .build();
                HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                MockIdp idp = new MockIdp(server, keyPair, rsaKey, server.getAddress().getPort());
                server.createContext("/.well-known/openid-configuration", idp::discovery);
                server.createContext("/jwks", idp::jwks);
                server.createContext("/token", idp::token);
                server.start();
                return idp;
            } catch (Exception e) {
                throw new IllegalStateException("无法启动 mock IdP", e);
            }
        }

        String issuer() {
            return "http://127.0.0.1:" + port;
        }

        void stop() {
            server.stop(0);
        }

        private void discovery(HttpExchange exchange) throws IOException {
            String body = "{"
                    + "\"issuer\":\"" + issuer() + "\","
                    + "\"authorization_endpoint\":\"" + issuer() + "/authorize\","
                    + "\"token_endpoint\":\"" + issuer() + "/token\","
                    + "\"jwks_uri\":\"" + issuer() + "/jwks\""
                    + "}";
            respond(exchange, body);
        }

        private void jwks(HttpExchange exchange) throws IOException {
            respond(exchange, new JWKSet(rsaKey.toPublicJWK()).toString());
        }

        private void token(HttpExchange exchange) throws IOException {
            try {
                JWTClaimsSet claims = new JWTClaimsSet.Builder()
                        .issuer(issuer())
                        .audience("test-client")
                        .subject("oidc-alice")
                        .issueTime(new Date())
                        .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                        .claim("nonce", nonce)
                        .claim("preferred_username", "oidc-alice")
                        .claim("name", "OIDC Alice")
                        .claim("email", "oidc-alice@example.com")
                        .build();
                SignedJWT jwt = new SignedJWT(
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(), claims);
                jwt.sign(new RSASSASigner((RSAPrivateKey) keyPair.getPrivate()));
                respond(exchange, "{\"id_token\":\"" + jwt.serialize() + "\",\"token_type\":\"Bearer\"}");
            } catch (Exception e) {
                exchange.sendResponseHeaders(500, -1);
                exchange.close();
            }
        }

        private void respond(HttpExchange exchange, String body) throws IOException {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        }
    }
}
