package com.projet.tp_test.controller;

import com.projet.tp_test.dto.AuthResponse;
import com.projet.tp_test.dto.ErrorResponse;
import com.projet.tp_test.dto.LoginRequest;
import com.projet.tp_test.dto.RegisterRequest;
import com.projet.tp_test.dto.UserResponse;
import com.projet.tp_test.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Opérations publiques d'inscription et de connexion")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Inscrire un compte USER", description = "Crée un compte utilisateur avec le rôle USER imposé côté serveur.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Compte créé",
                    headers = @Header(name = "Location", description = "Lien vers le compte créé", schema = @Schema(type = "string")),
                    content = @Content(schema = @Schema(implementation = UserResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest body) {
        UserResponse user = authService.register(body);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/users/{id}")
                .buildAndExpand(user.getId())
                .toUri();
        return ResponseEntity.created(uri).body(user);
    }

    @PostMapping("/login")
    @Operation(summary = "Obtenir un jeton JWT", description = "Vérifie l'email et le mot de passe et délivre un Bearer token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Jeton généré", content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Identifiants invalides", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest body) {
        return ResponseEntity.ok(authService.login(body));
    }
}
