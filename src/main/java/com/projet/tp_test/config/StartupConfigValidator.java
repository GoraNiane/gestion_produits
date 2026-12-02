package com.projet.tp_test.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
@ConditionalOnBean(DataSource.class)
public class StartupConfigValidator {

    private final DataSourceProperties dataSourceProperties;

    public StartupConfigValidator(DataSourceProperties dataSourceProperties) {
        this.dataSourceProperties = dataSourceProperties;
    }

    @PostConstruct
    public void validateRequiredSecrets() {
        requireResolved(dataSourceProperties.getUrl(), "DB_URL");
        requireResolved(dataSourceProperties.getUsername(), "DB_USERNAME");
        requireResolved(dataSourceProperties.getPassword(), "DB_PASSWORD");
    }

    private void requireResolved(String value, String envVarName) {
        if (value == null || value.isBlank() || (value.startsWith("${") && value.endsWith("}"))) {
            throw new IllegalStateException("La variable de configuration obligatoire " + envVarName + " est manquante ou vide.");
        }
    }
}
