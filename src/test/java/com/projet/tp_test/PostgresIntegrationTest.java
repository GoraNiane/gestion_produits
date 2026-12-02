package com.projet.tp_test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projet.tp_test.entity.Product;
import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.repository.ProductRepository;
import com.projet.tp_test.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PostgresIntegrationTest {

    private static final String TEST_SECRET_BASE64 = generateRandomSecretBase64();

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret-base64", () -> TEST_SECRET_BASE64);
    }

    private static String generateRandomSecretBase64() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void repository_enforcesUniqueEmailInPostgresAndStoresRoleAsStringAndExactPrice() {
        User first = userRepository.saveAndFlush(new User(
                "Alice",
                "alice@example.com",
                passwordEncoder.encode("Password123!"),
                Role.ADMIN
        ));

        String storedRole = jdbcTemplate.queryForObject(
                "SELECT role FROM users WHERE id = ?",
                String.class,
                first.getId()
        );
        assertThat(storedRole).isEqualTo("ADMIN");

        // Contournement volontaire du service : PostgreSQL doit rejeter le doublon
        User duplicate = new User(
                "Alice Deux",
                "alice@example.com",
                passwordEncoder.encode("Password456!"),
                Role.USER
        );
        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);

        Product p1 = productRepository.saveAndFlush(new Product("Câble", null, new BigDecimal("0.01")));
        Product p2 = productRepository.saveAndFlush(new Product("Souris", "USB", new BigDecimal("12.34")));

        assertThat(productRepository.findById(p1.getId()).orElseThrow().getPrice())
                .isEqualByComparingTo("0.01");
        assertThat(productRepository.findById(p2.getId()).orElseThrow().getPrice())
                .isEqualByComparingTo("12.34");
    }

    @Test
    void endToEndWithPostgres_coversAuthRolesCrudConflictsAndPersistence() throws Exception {
        User admin = userRepository.saveAndFlush(new User(
                "Admin Root",
                "admin@example.com",
                passwordEncoder.encode("AdminPass123!"),
                Role.ADMIN
        ));

        // Inscription publique -> USER
        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Alice Dupont  \",\"email\":\"  ALICE@Example.COM \",\"password\":\"UserPass123!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andReturn();
        Long aliceId = objectMapper.readTree(registerResult.getResponse().getContentAsString()).get("id").asLong();

        String adminToken = login("admin@example.com", "AdminPass123!");
        String aliceToken = login("alice@example.com", "UserPass123!");

        // Produit créé par ADMIN, consulté par USER, écriture refusée à USER
        MvcResult createdProduct = mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Écran 27  \",\"description\":\"4K\",\"price\":299.99}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long productId = objectMapper.readTree(createdProduct.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(299.99));

        mockMvc.perform(delete("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isForbidden());
        assertThat(productRepository.findById(productId)).isPresent();

        // Conflit email 409 sur PUT et conservation du propre email
        mockMvc.perform(put("/api/users/" + aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"email\":\"ADMIN@example.com\",\"role\":\"USER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.email").exists());

        String aliceHashBefore = userRepository.findById(aliceId).orElseThrow().getPassword();
        mockMvc.perform(put("/api/users/" + aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice Updated\",\"email\":\"alice@example.com\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        assertThat(userRepository.findById(aliceId).orElseThrow().getPassword()).isEqualTo(aliceHashBefore);

        // Le jeton d'Alice émis quand elle était USER obtient désormais ADMIN car le rôle est lu en base
        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk());

        // Suppression d'Alice par ADMIN -> le jeton d'Alice reçoit 401 dès la requête suivante
        mockMvc.perform(delete("/api/users/" + aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isUnauthorized());

        assertThat(admin.getId()).isNotNull();
    }

    @Test
    void swaggerAndOpenApi_arePublicAndDeclareBearerAuthForProtectedOperations() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/users'].get.security[0].bearerAuth").isArray());

        mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("accessToken").asText();
    }
}
