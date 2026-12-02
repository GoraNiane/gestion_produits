package com.projet.tp_test.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.projet.tp_test.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonIgnoreProperties(ignoreUnknown = false)
@Schema(description = "Données de création administrative d'un utilisateur")
public class UserCreateRequest {

    @Schema(description = "Nom complet de l'utilisateur (2 à 100 caractères après nettoyage)", example = "Bob Martin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Adresse email unique (254 caractères max)", example = "bob.martin@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "Mot de passe (8 à 72 caractères, espaces conservés)", example = "SecretPass123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @Schema(description = "Rôle attribué à l'utilisateur", example = "USER", requiredMode = Schema.RequiredMode.REQUIRED)
    private Role role;

    public UserCreateRequest() {
    }

    public UserCreateRequest(String name, String email, String password, Role role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "UserCreateRequest{name='" + name + "', email='" + email + "', role=" + role + "}";
    }
}
