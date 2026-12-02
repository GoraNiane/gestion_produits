package com.projet.tp_test.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.projet.tp_test.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonIgnoreProperties(ignoreUnknown = false)
@Schema(description = "Données de mise à jour d'un utilisateur (mot de passe facultatif)")
public class UserUpdateRequest {

    @Schema(description = "Nom complet de l'utilisateur (2 à 100 caractères après nettoyage)", example = "Bob Martin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Adresse email unique (254 caractères max)", example = "bob.martin@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "Nouveau mot de passe facultatif (si absent, l'ancien hachage est conservé ; si présent, doit être non null et valide)", example = "NouveauMotDePasse123!", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String password;

    @JsonIgnore
    private boolean passwordProvided;

    @Schema(description = "Rôle de l'utilisateur", example = "ADMIN", requiredMode = Schema.RequiredMode.REQUIRED)
    private Role role;

    public UserUpdateRequest() {
    }

    public UserUpdateRequest(String name, String email, Role role) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.passwordProvided = false;
    }

    public UserUpdateRequest(String name, String email, String password, Role role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.passwordProvided = true;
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
        this.passwordProvided = true;
    }

    @JsonIgnore
    public boolean isPasswordProvided() {
        return passwordProvided;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "UserUpdateRequest{name='" + name + "', email='" + email + "', role=" + role + "}";
    }
}
