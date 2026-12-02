package com.projet.tp_test.service;

import com.projet.tp_test.dto.AuthResponse;
import com.projet.tp_test.dto.LoginRequest;
import com.projet.tp_test.dto.RegisterRequest;
import com.projet.tp_test.dto.UserResponse;
import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.exception.EmailAlreadyUsedException;
import com.projet.tp_test.exception.InvalidCredentialsException;
import com.projet.tp_test.exception.ValidationException;
import com.projet.tp_test.repository.UserRepository;
import com.projet.tp_test.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ValidationService validationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            ValidationService validationService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        if (!request.getUnknownFields().isEmpty()) {
            for (String key : request.getUnknownFields().keySet()) {
                if ("role".equals(key)) {
                    errors.put("role", "Le champ role n'est pas autorisé");
                } else {
                    errors.put(key, "Champ non reconnu");
                }
            }
        }

        String name = validationService.validateAndNormalizeName(request.getName(), errors);
        String email = validationService.validateAndNormalizeEmail(request.getEmail(), errors);
        String password = validationService.validatePassword(request.getPassword(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException("Cette adresse email est déjà utilisée");
        }

        String hashedPassword = passwordEncoder.encode(password);
        User user = new User(name, email, hashedPassword, Role.USER);
        User saved = userRepository.save(user);

        return new UserResponse(saved.getId(), saved.getName(), saved.getEmail(), saved.getRole());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        if (request.getEmail() == null || request.getEmail().strip().isEmpty()) {
            errors.put("email", "L'adresse email est obligatoire");
        }
        if (request.getPassword() == null || request.getPassword().isEmpty()) {
            errors.put("password", "Le mot de passe est obligatoire");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        String normalizedEmail = validationService.normalizeEmailForLookup(request.getEmail());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Identifiants invalides"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Identifiants invalides");
        }

        String accessToken = jwtService.generateToken(user);
        return new AuthResponse(accessToken, "Bearer", jwtService.getTtlSeconds());
    }
}
