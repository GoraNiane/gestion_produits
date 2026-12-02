package com.projet.tp_test.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Réponse d'authentification contenant le jeton JWT")
public class AuthResponse {

    @Schema(description = "Jeton d'accès JWT signé (HS256)", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String accessToken;

    @Schema(description = "Type de jeton", example = "Bearer")
    private String tokenType;

    @Schema(description = "Durée de validité du jeton en secondes", example = "900")
    private long expiresIn;

    public AuthResponse() {
    }

    public AuthResponse(String accessToken, String tokenType, long expiresIn) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }

    @Override
    public String toString() {
        return "AuthResponse{tokenType='" + tokenType + "', expiresIn=" + expiresIn + "}";
    }
}
