package com.projet.tp_test.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public ValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public ValidationException(String field, String errorMessage) {
        super("Données invalides");
        Map<String, String> map = new LinkedHashMap<>();
        map.put(field, errorMessage);
        this.errors = Collections.unmodifiableMap(map);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
