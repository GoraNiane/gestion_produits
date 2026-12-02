package com.projet.tp_test.service;

import com.projet.tp_test.dto.ProductRequest;
import com.projet.tp_test.dto.ProductResponse;
import com.projet.tp_test.entity.Product;
import com.projet.tp_test.exception.ResourceNotFoundException;
import com.projet.tp_test.exception.ValidationException;
import com.projet.tp_test.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ValidationService validationService;

    public ProductService(ProductRepository productRepository, ValidationService validationService) {
        this.productRepository = productRepository;
        this.validationService = validationService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String name = validationService.validateAndNormalizeName(request.getName(), errors);
        String description = validationService.validateDescription(request.getDescription(), errors);
        BigDecimal price = validationService.validatePrice(request.getPrice(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        Product product = new Product(name, description, price);
        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));

        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String name = validationService.validateAndNormalizeName(request.getName(), errors);
        String description = validationService.validateDescription(request.getDescription(), errors);
        BigDecimal price = validationService.validatePrice(request.getPrice(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        existing.setName(name);
        existing.setDescription(description);
        existing.setPrice(price);

        Product saved = productRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        productRepository.delete(existing);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice()
        );
    }
}
