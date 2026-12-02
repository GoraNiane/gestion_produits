package com.projet.tp_test.service;

import com.projet.tp_test.entity.Role;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationServiceTest {

    private final ValidationService validationService = new ValidationService();

    @Test
    void validateAndNormalizeName_acceptsValidAndBoundaryValues() {
        Map<String, String> errors = new LinkedHashMap<>();

        assertThat(validationService.validateAndNormalizeName("AB", errors)).isEqualTo("AB");
        assertThat(validationService.validateAndNormalizeName("  Clavier  ", errors)).isEqualTo("Clavier");
        assertThat(validationService.validateAndNormalizeName("a".repeat(100), errors)).hasSize(100);
        assertThat(errors).isEmpty();
    }

    @Test
    void validateAndNormalizeName_rejectsInvalidValues() {
        for (String invalid : new String[]{null, "", "   ", "A", "  A  ", "a".repeat(101)}) {
            Map<String, String> errors = new LinkedHashMap<>();
            assertThat(validationService.validateAndNormalizeName(invalid, errors)).isNull();
            assertThat(errors).containsKey("name");
        }
    }

    @Test
    void validateAndNormalizeEmail_normalizesLocaleIndependentlyAndAccepts254Chars() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            Map<String, String> errors = new LinkedHashMap<>();

            String normalized = validationService.validateAndNormalizeEmail("  ALICE.II@Example.COM  ", errors);
            assertThat(normalized).isEqualTo("alice.ii@example.com");
            assertThat(errors).isEmpty();

            String localPart64 = "a".repeat(64);
            String domain189 = "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(57) + ".com";
            String email254 = localPart64 + "@" + domain189;
            assertThat(email254).hasSize(254);

            assertThat(validationService.validateAndNormalizeEmail(email254, errors)).isEqualTo(email254);
            assertThat(errors).isEmpty();
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void validateAndNormalizeEmail_rejectsInvalidAnd255Chars() {
        String localPart64 = "a".repeat(64);
        String domain190 = "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(58) + ".com";
        String email255 = localPart64 + "@" + domain190;
        assertThat(email255).hasSize(255);

        for (String invalid : new String[]{null, "", "   ", "sans-arobase", "alice@", "@example.com", "a..b@example.com", email255}) {
            Map<String, String> errors = new LinkedHashMap<>();
            assertThat(validationService.validateAndNormalizeEmail(invalid, errors)).isNull();
            assertThat(errors).containsKey("email");
        }
    }

    @Test
    void validatePassword_preservesSpacesAndChecksUnicodeBoundaries() {
        Map<String, String> errors = new LinkedHashMap<>();

        String withSpaces = "  pass 12  ";
        assertThat(validationService.validatePassword(withSpaces, errors)).isEqualTo(withSpaces);
        assertThat(validationService.validatePassword("a".repeat(8), errors)).hasSize(8);
        assertThat(validationService.validatePassword("a".repeat(72), errors)).hasSize(72);
        assertThat(validationService.validatePassword("é".repeat(8), errors)).isEqualTo("é".repeat(8));
        assertThat(validationService.validatePassword("        ", errors)).isEqualTo("        ");
        assertThat(errors).isEmpty();
    }

    @Test
    void validatePassword_rejectsTooShortTooLongAndNull() {
        for (String invalid : new String[]{null, "", "1234567", "a".repeat(73)}) {
            Map<String, String> errors = new LinkedHashMap<>();
            assertThat(validationService.validatePassword(invalid, errors)).isNull();
            assertThat(errors).containsKey("password");
        }
    }

    @Test
    void validateRole_acceptsValidAndRejectsNull() {
        Map<String, String> errors = new LinkedHashMap<>();
        assertThat(validationService.validateRole(Role.USER, errors)).isEqualTo(Role.USER);
        assertThat(validationService.validateRole(Role.ADMIN, errors)).isEqualTo(Role.ADMIN);
        assertThat(errors).isEmpty();

        assertThat(validationService.validateRole(null, errors)).isNull();
        assertThat(errors).containsKey("role");
    }

    @Test
    void validateDescription_acceptsNullEmptyAnd1000CharsRejects1001() {
        Map<String, String> errors = new LinkedHashMap<>();
        assertThat(validationService.validateDescription(null, errors)).isNull();
        assertThat(validationService.validateDescription("", errors)).isEmpty();
        assertThat(validationService.validateDescription("x".repeat(1000), errors)).hasSize(1000);
        assertThat(errors).isEmpty();

        assertThat(validationService.validateDescription("x".repeat(1001), errors)).isNull();
        assertThat(errors).containsKey("description");
    }

    @Test
    void validatePrice_acceptsValidAndRejectsInvalidWithoutRounding() {
        Map<String, String> errors = new LinkedHashMap<>();
        assertThat(validationService.validatePrice(new BigDecimal("0.01"), errors)).isEqualByComparingTo("0.01");
        assertThat(validationService.validatePrice(new BigDecimal("1"), errors)).isEqualByComparingTo("1");
        assertThat(validationService.validatePrice(new BigDecimal("12.34"), errors)).isEqualByComparingTo("12.34");
        assertThat(errors).isEmpty();

        for (BigDecimal invalid : new BigDecimal[]{
                null,
                BigDecimal.ZERO,
                new BigDecimal("-1.00"),
                new BigDecimal("1.234"),
                new BigDecimal("1.230")
        }) {
            Map<String, String> invalidErrors = new LinkedHashMap<>();
            assertThat(validationService.validatePrice(invalid, invalidErrors)).isNull();
            assertThat(invalidErrors).containsKey("price");
        }
    }
}
