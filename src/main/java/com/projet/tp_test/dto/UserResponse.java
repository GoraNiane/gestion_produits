package com.projet.tp_test.dto;

import com.projet.tp_test.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Représentation publique d'un utilisateur (sans mot de passe)")
public class UserResponse {

    @Schema(description = "Identifiant unique de l'utilisateur", example = "1")
    private Long id;

    @Schema(description = "Nom de l'utilisateur", example = "Alice Dupont")
    private String name;

    @Schema(description = "Adresse email de l'utilisateur", example = "alice.dupont@example.com")
    private String email;

    @Schema(description = "Rôle actuel de l'utilisateur", example = "USER")
    private Role role;

    public UserResponse() {
    }

    public UserResponse(Long id, String name, String email, Role role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
