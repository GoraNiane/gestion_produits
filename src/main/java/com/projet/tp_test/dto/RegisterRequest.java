package com.projet.tp_test.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = false)
@Schema(description = "Données d'inscription publique d'un utilisateur (le rôle USER est toujours attribué par le serveur)")
public class RegisterRequest {

    @Schema(description = "Nom complet de l'utilisateur (2 à 100 caractères après suppression des espaces périphériques)", example = "Alice Dupont", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Adresse email unique (254 caractères max)", example = "alice.dupont@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "Mot de passe (8 à 72 caractères, espaces conservés)", example = "MonMotDePasse123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @JsonIgnore
    private final Map<String, Object> unknownFields = new LinkedHashMap<>();

    public RegisterRequest() {
    }

    public RegisterRequest(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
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

    @JsonAnySetter
    public void addUnknownField(String key, Object value) {
        this.unknownFields.put(key, value);
    }

    @JsonIgnore
    public Map<String, Object> getUnknownFields() {
        return Collections.unmodifiableMap(unknownFields);
    }

    @Override
    public String toString() {
        return "RegisterRequest{name='" + name + "', email='" + email + "'}";
    }
}
