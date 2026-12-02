package com.projet.tp_test.config;

import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.repository.UserRepository;
import com.projet.tp_test.service.ValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Profile("bootstrap")
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UserRepository userRepository;
    private final ValidationService validationService;
    private final PasswordEncoder passwordEncoder;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public BootstrapAdminRunner(
            UserRepository userRepository,
            ValidationService validationService,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin.name:}") String adminName,
            @Value("${app.bootstrap.admin.email:}") String adminEmail,
            @Value("${app.bootstrap.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.passwordEncoder = passwordEncoder;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            log.info("Profil bootstrap actif, mais un compte ADMIN existe déjà : aucune modification effectuée.");
            return;
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String validatedName = validationService.validateAndNormalizeName(
                adminName == null || adminName.isEmpty() ? null : adminName, errors);
        String validatedEmail = validationService.validateAndNormalizeEmail(
                adminEmail == null || adminEmail.isEmpty() ? null : adminEmail, errors);
        String validatedPassword = validationService.validatePassword(
                adminPassword == null || adminPassword.isEmpty() ? null : adminPassword, errors);

        if (!errors.isEmpty()) {
            throw new IllegalStateException(
                    "Initialisation bootstrap impossible : variables BOOTSTRAP_ADMIN_* manquantes ou invalides ("
                            + String.join(", ", errors.keySet()) + ")."
            );
        }

        if (userRepository.existsByEmail(validatedEmail)) {
            throw new IllegalStateException(
                    "Initialisation bootstrap arrêtée : l'adresse email fournie est déjà attribuée à un compte existant."
            );
        }

        String hashedPassword = passwordEncoder.encode(validatedPassword);
        User admin = new User(validatedName, validatedEmail, hashedPassword, Role.ADMIN);
        User saved = userRepository.save(admin);

        log.info("Premier compte ADMIN initialisé avec succès (id={}, email={}). "
                + "Arrêtez l'application, retirez le profil bootstrap et supprimez les variables BOOTSTRAP_ADMIN_*.",
                saved.getId(), saved.getEmail());
    }
}
