package com.projet.tp_test.service;

import com.projet.tp_test.entity.Role;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class ValidationService {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MAX_EMAIL_LOCAL_PART_LENGTH = 64;
    private static final int MIN_PASSWORD_CODE_POINTS = 8;
    private static final int MAX_PASSWORD_LENGTH = 72;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_PRICE_SCALE = 2;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$"
    );

    public String validateAndNormalizeName(String rawName, Map<String, String> errors) {
        if (rawName == null) {
            errors.put("name", "Le nom est obligatoire");
            return null;
        }
        String cleaned = rawName.strip();
        int length = cleaned.codePointCount(0, cleaned.length());
        if (length == 0) {
            errors.put("name", "Le nom est obligatoire");
            return null;
        }
        if (length < MIN_NAME_LENGTH || length > MAX_NAME_LENGTH) {
            errors.put("name", "Le nom doit contenir entre 2 et 100 caractères après nettoyage");
            return null;
        }
        return cleaned;
    }

    public String validateAndNormalizeEmail(String rawEmail, Map<String, String> errors) {
        if (rawEmail == null) {
            errors.put("email", "L'adresse email est obligatoire");
            return null;
        }
        String cleaned = normalizeEmailForLookup(rawEmail);
        if (cleaned.isEmpty()) {
            errors.put("email", "L'adresse email est obligatoire");
            return null;
        }
        if (cleaned.length() > MAX_EMAIL_LENGTH) {
            errors.put("email", "L'adresse email ne doit pas dépasser 254 caractères");
            return null;
        }
        if (!isValidEmailFormat(cleaned)) {
            errors.put("email", "Le format de l'adresse email est invalide");
            return null;
        }
        return cleaned;
    }

    public String normalizeEmailForLookup(String rawEmail) {
        if (rawEmail == null) {
            return "";
        }
        return rawEmail.strip().toLowerCase(Locale.ROOT);
    }

    public String validatePassword(String rawPassword, Map<String, String> errors) {
        if (rawPassword == null) {
            errors.put("password", "Le mot de passe est obligatoire");
            return null;
        }
        int codePoints = rawPassword.codePointCount(0, rawPassword.length());
        if (codePoints < MIN_PASSWORD_CODE_POINTS) {
            errors.put("password", "Le mot de passe doit contenir au moins 8 caractères");
            return null;
        }
        int utf8Bytes = rawPassword.getBytes(StandardCharsets.UTF_8).length;
        if (codePoints > MAX_PASSWORD_LENGTH || utf8Bytes > MAX_PASSWORD_LENGTH) {
            errors.put("password", "Le mot de passe ne doit pas dépasser 72 caractères avant hachage");
            return null;
        }
        return rawPassword;
    }

    public Role validateRole(Role role, Map<String, String> errors) {
        if (role == null) {
            errors.put("role", "Le rôle est obligatoire (USER ou ADMIN)");
            return null;
        }
        return role;
    }

    public String validateDescription(String description, Map<String, String> errors) {
        if (description == null) {
            return null;
        }
        int length = description.codePointCount(0, description.length());
        if (length > MAX_DESCRIPTION_LENGTH) {
            errors.put("description", "La description ne doit pas dépasser 1000 caractères");
            return null;
        }
        return description;
    }

    public BigDecimal validatePrice(BigDecimal price, Map<String, String> errors) {
        if (price == null) {
            errors.put("price", "Le prix est obligatoire");
            return null;
        }
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            errors.put("price", "Le prix doit être strictement positif");
            return null;
        }
        if (price.scale() > MAX_PRICE_SCALE) {
            errors.put("price", "Le prix doit comporter au maximum deux chiffres après la virgule");
            return null;
        }
        if (price.precision() - price.scale() > 17) {
            errors.put("price", "Le prix dépasse la capacité maximale autorisée");
            return null;
        }
        return price;
    }

    private boolean isValidEmailFormat(String normalizedEmail) {
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return false;
        }
        int atIndex = normalizedEmail.indexOf('@');
        if (atIndex <= 0 || atIndex > MAX_EMAIL_LOCAL_PART_LENGTH) {
            return false;
        }
        String localPart = normalizedEmail.substring(0, atIndex);
        return !localPart.startsWith(".") && !localPart.endsWith(".") && !localPart.contains("..");
    }
}
