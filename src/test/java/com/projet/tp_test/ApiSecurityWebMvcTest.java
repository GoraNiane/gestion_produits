package com.projet.tp_test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projet.tp_test.config.OpenApiConfig;
import com.projet.tp_test.controller.AuthController;
import com.projet.tp_test.controller.CustomErrorController;
import com.projet.tp_test.controller.ProductController;
import com.projet.tp_test.controller.UserController;
import com.projet.tp_test.entity.Product;
import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.exception.GlobalExceptionHandler;
import com.projet.tp_test.repository.ProductRepository;
import com.projet.tp_test.repository.UserRepository;
import com.projet.tp_test.security.JwtAuthenticationFilter;
import com.projet.tp_test.security.JwtService;
import com.projet.tp_test.security.RestAccessDeniedHandler;
import com.projet.tp_test.security.RestAuthenticationEntryPoint;
import com.projet.tp_test.security.SecurityConfig;
import com.projet.tp_test.service.AuthService;
import com.projet.tp_test.service.ProductService;
import com.projet.tp_test.service.UserService;
import com.projet.tp_test.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                AuthController.class,
                ProductController.class,
                UserController.class,
                CustomErrorController.class
        },
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class
)
@Import({
        SecurityConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        AuthService.class,
        ProductService.class,
        UserService.class,
        ValidationService.class,
        OpenApiConfig.class
})
class ApiSecurityWebMvcTest {

    private static final String TEST_SECRET_BASE64 = generateTestSecretBase64();

    @DynamicPropertySource
    static void jwtProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret-base64", () -> TEST_SECRET_BASE64);
        registry.add("app.jwt.ttl-seconds", () -> "900");
        registry.add("springdoc.api-docs.enabled", () -> "true");
        registry.add("springdoc.swagger-ui.enabled", () -> "true");
    }

    private static String generateTestSecretBase64() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private ProductRepository productRepository;

    private Map<Long, User> usersStore;
    private Map<Long, Product> productsStore;
    private AtomicLong userSeq;
    private AtomicLong productSeq;

    @BeforeEach
    void setUpInMemoryRepositories() {
        usersStore = new LinkedHashMap<>();
        productsStore = new LinkedHashMap<>();
        userSeq = new AtomicLong(1);
        productSeq = new AtomicLong(1);

        when(userRepository.findAll(any(Sort.class))).thenAnswer(inv ->
                usersStore.values().stream().sorted(Comparator.comparing(User::getId)).toList());
        when(userRepository.findById(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(usersStore.get(inv.getArgument(0, Long.class))));
        when(userRepository.findByEmail(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersStore.values().stream().filter(u -> u.getEmail().equals(email)).findFirst();
        });
        when(userRepository.existsByEmail(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersStore.values().stream().anyMatch(u -> u.getEmail().equals(email));
        });
        when(userRepository.existsByEmailAndIdNot(anyString(), anyLong())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            Long id = inv.getArgument(1, Long.class);
            return usersStore.values().stream().anyMatch(u -> u.getEmail().equals(email) && !u.getId().equals(id));
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0, User.class);
            if (u.getId() == null) {
                u.setId(userSeq.getAndIncrement());
            }
            usersStore.put(u.getId(), u);
            return u;
        });
        doAnswer(inv -> {
            User u = inv.getArgument(0, User.class);
            usersStore.remove(u.getId());
            return null;
        }).when(userRepository).delete(any(User.class));

        when(productRepository.findAll(any(Sort.class))).thenAnswer(inv ->
                productsStore.values().stream().sorted(Comparator.comparing(Product::getId)).toList());
        when(productRepository.findById(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(productsStore.get(inv.getArgument(0, Long.class))));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0, Product.class);
            if (p.getId() == null) {
                p.setId(productSeq.getAndIncrement());
            }
            productsStore.put(p.getId(), p);
            return p;
        });
        doAnswer(inv -> {
            Product p = inv.getArgument(0, Product.class);
            productsStore.remove(p.getId());
            return null;
        }).when(productRepository).delete(any(Product.class));
    }

    private User seedUser(String name, String email, String rawPassword, Role role) {
        User user = new User(name, email, passwordEncoder.encode(rawPassword), role);
        user.setId(userSeq.getAndIncrement());
        usersStore.put(user.getId(), user);
        return user;
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    @Test
    void registerAndLogin_enforcesUserRoleNormalizationAndGenericAuthErrors() throws Exception {
        // Inscription avec rôle explicite -> 400 sans création
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"email\":\"alice@example.com\",\"password\":\"MonMotDePasse123!\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.role").exists());
        assertThat(usersStore).isEmpty();

        // Inscription valide -> 201 + Location + USER + normalisation + sans password
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Clavier  \",\"email\":\"  ALICE@Example.COM  \",\"password\":\"  pass 123  \"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/users/")))
                .andExpect(jsonPath("$.name").value("Clavier"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        assertThat(regResult.getResponse().getContentAsString()).doesNotContain("pass 123");

        // Doublon après normalisation -> 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice Bis\",\"email\":\"alice@example.com\",\"password\":\"AutrePass123!\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors.email").exists());

        // Connexion réussie avec espaces conservés dans le mot de passe et sans session
        MvcResult loginOk = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"  alice@EXAMPLE.com \",\"password\":\"  pass 123  \"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("JSESSIONID"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();
        assertThat(loginOk.getRequest().getSession(false)).isNull();

        // Email inconnu vs mauvais mot de passe -> même message générique en 401
        String unknownResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inconnu@example.com\",\"password\":\"  pass 123  \"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andReturn().getResponse().getContentAsString();

        String badPassResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"mauvaisMotDePasse\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownResp).isEqualTo(badPassResp);

        // JSON mal formé -> 400
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void jwtSecurity_enforcesTokensRolesDeletionDowngradeAndStatelessness() throws Exception {
        User user = seedUser("User One", "user@example.com", "Password123!", Role.USER);
        User admin = seedUser("Admin One", "admin@example.com", "Password123!", Role.ADMIN);

        String userToken = loginAndGetToken("user@example.com", "Password123!");
        String adminToken = loginAndGetToken("admin@example.com", "Password123!");

        // Token absent / altéré / non signé / expiré -> 401 JSON
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        JwtService expiredIssuer = new JwtService(
                TEST_SECRET_BASE64,
                10,
                Clock.fixed(Instant.now().minusSeconds(120), ZoneOffset.UTC)
        );
        String expiredToken = expiredIssuer.generateToken(admin);
        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // USER ne peut ni écrire un produit ni accéder à /api/users (même son propre compte) -> 403
        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Souris\",\"price\":19.99}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users/" + user.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Rétrogradation ADMIN -> USER : le token déjà émis perd ses droits dès la requête suivante
        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        admin.setRole(Role.USER);
        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Suppression du compte : le token déjà émis renvoie 401 dès la requête suivante
        usersStore.remove(admin.getId());
        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void productCrudAndValidation_enforcesAllRulesAndStatuses() throws Exception {
        seedUser("User One", "user@example.com", "Password123!", Role.USER);
        seedUser("Admin One", "admin@example.com", "Password123!", Role.ADMIN);
        String userToken = loginAndGetToken("user@example.com", "Password123!");
        String adminToken = loginAndGetToken("admin@example.com", "Password123!");

        // Liste vide -> 200 []
        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Cas invalides sur POST (1.230, 1.234, 0, -5, nom 1 car, desc 1001 car)
        for (String invalidPayload : new String[]{
                "{\"name\":\"Clavier\",\"price\":1.230}",
                "{\"name\":\"Clavier\",\"price\":1.234}",
                "{\"name\":\"Clavier\",\"price\":0}",
                "{\"name\":\"Clavier\",\"price\":-1}",
                "{\"name\":\"A\",\"price\":10}",
                "{\"name\":\"Clavier\",\"description\":\"" + "d".repeat(1001) + "\",\"price\":12.34}"
        }) {
            mockMvc.perform(post("/api/products")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidPayload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
        assertThat(productsStore).isEmpty();

        // Création valide -> 201 + Location
        MvcResult created = mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Clavier  \",\"description\":null,\"price\":12.34}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/products/1")))
                .andExpect(jsonPath("$.name").value("Clavier"))
                .andExpect(jsonPath("$.price").value(12.34))
                .andReturn();
        Long productId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Consultation USER -> 200
        mockMvc.perform(get("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Clavier"));

        // PUT invalide -> 400 sans modification
        mockMvc.perform(put("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"price\":1.230}"))
                .andExpect(status().isBadRequest());
        assertThat(productsStore.get(productId).getName()).isEqualTo("Clavier");

        // PUT valide -> 200
        mockMvc.perform(put("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Clavier Pro\",\"description\":\"Mécanique\",\"price\":0.01}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Clavier Pro"))
                .andExpect(jsonPath("$.price").value(0.01));

        // USER écriture -> 403 sans modification
        mockMvc.perform(put("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Piraté\",\"price\":1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());
        assertThat(productsStore).containsKey(productId);

        // Identifiant mal formé -> 400 ; absent -> 404
        mockMvc.perform(get("/api/products/abc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(get("/api/products/999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // DELETE ADMIN -> 204 sans corps ; re-GET & re-DELETE -> 404
        mockMvc.perform(delete("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent())
                .andExpect(jsonPath("$").doesNotExist());

        mockMvc.perform(get("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void userCrudByAdmin_handlesPasswordOmissionNullAndEmailConflicts() throws Exception {
        seedUser("Admin One", "admin@example.com", "Password123!", Role.ADMIN);
        seedUser("Other User", "other@example.com", "Password123!", Role.USER);
        String adminToken = loginAndGetToken("admin@example.com", "Password123!");

        // Rôle inconnu -> 400
        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"email\":\"bob@example.com\",\"password\":\"Password123!\",\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.role").exists());

        // Création valide -> 201 + Location
        MvcResult created = mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Martin\",\"email\":\"bob@example.com\",\"password\":\"InitialPass123!\",\"role\":\"USER\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/users/")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        Long bobId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        String initialHash = usersStore.get(bobId).getPassword();

        // PUT avec password: null -> 400 sans modification
        mockMvc.perform(put("/api/users/" + bobId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Martin\",\"email\":\"bob@example.com\",\"password\":null,\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        assertThat(usersStore.get(bobId).getPassword()).isEqualTo(initialHash);

        // PUT en omettant password et en gardant son propre email -> 200 et hachage conservé
        mockMvc.perform(put("/api/users/" + bobId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Modifié\",\"email\":\"BOB@example.com\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bob Modifié"))
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
        assertThat(usersStore.get(bobId).getPassword()).isEqualTo(initialHash);

        // PUT avec email d'un autre compte -> 409
        mockMvc.perform(put("/api/users/" + bobId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"email\":\"  OTHER@example.com \",\"role\":\"USER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors.email").exists());

        // PUT avec nouveau mot de passe -> connexion ok avec nouveau, refusée avec ancien
        mockMvc.perform(put("/api/users/" + bobId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"email\":\"bob@example.com\",\"password\":\"NouveauPass123!\",\"role\":\"USER\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"InitialPass123!\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"NouveauPass123!\"}"))
                .andExpect(status().isOk());

        // Erreur DB non liée à l'email -> ne doit pas retourner 409 email conflict
        when(productRepository.save(any(Product.class))).thenThrow(new DataIntegrityViolationException("other constraint"));
        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ecran\",\"price\":150.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").doesNotExist());
    }

    @Test
    void swaggerEndpoints_areNotBlockedBySecurity() throws Exception {
        for (String path : new String[]{"/swagger-ui.html", "/swagger-ui/index.html", "/v3/api-docs", "/v3/api-docs.yaml"}) {
            int statusCode = mockMvc.perform(get(path))
                    .andReturn()
                    .getResponse()
                    .getStatus();
            assertThat(statusCode).isNotIn(401, 403);
        }
    }
}
