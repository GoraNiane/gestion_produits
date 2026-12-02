package com.projet.tp_test.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = false)
@Schema(description = "Données de création ou de mise à jour d'un produit")
public class ProductRequest {

    @Schema(description = "Nom du produit (2 à 100 caractères après nettoyage)", example = "Clavier mécanique", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Description facultative du produit (1000 caractères max)", example = "Clavier mécanique rétroéclairé AZERTY", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String description;

    @Schema(description = "Prix strictement positif avec au maximum 2 décimales exactes", example = "89.99", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal price;

    public ProductRequest() {
    }

    public ProductRequest(String name, String description, BigDecimal price) {
        this.name = name;
        this.description = description;
        this.price = price;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
