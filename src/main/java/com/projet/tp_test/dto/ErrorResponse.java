package com.projet.tp_test.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Schema(description = "Format centralisé des erreurs API")
public class ErrorResponse {

    @Schema(description = "Code de statut HTTP", example = "400")
    private int status;

    @Schema(description = "Message d'erreur général", example = "Données invalides")
    private String message;

    @Schema(description = "Détail des erreurs par champ")
    private Map<String, String> errors;

    public ErrorResponse() {
        this.errors = Collections.emptyMap();
    }

    public ErrorResponse(int status, String message) {
        this.status = status;
        this.message = message;
        this.errors = Collections.emptyMap();
    }

    public ErrorResponse(int status, String message, Map<String, String> errors) {
        this.status = status;
        this.message = message;
        this.errors = errors == null ? Collections.emptyMap() : new LinkedHashMap<>(errors);
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public void setErrors(Map<String, String> errors) {
        this.errors = errors == null ? Collections.emptyMap() : new LinkedHashMap<>(errors);
    }
}
