package com.projet.tp_test.service;

import com.projet.tp_test.dto.UserCreateRequest;
import com.projet.tp_test.dto.UserResponse;
import com.projet.tp_test.dto.UserUpdateRequest;
import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.exception.EmailAlreadyUsedException;
import com.projet.tp_test.exception.ResourceNotFoundException;
import com.projet.tp_test.exception.ValidationException;
import com.projet.tp_test.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ValidationService validationService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            ValidationService validationService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        return toResponse(user);
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String name = validationService.validateAndNormalizeName(request.getName(), errors);
        String email = validationService.validateAndNormalizeEmail(request.getEmail(), errors);
        String password = validationService.validatePassword(request.getPassword(), errors);
        Role role = validationService.validateRole(request.getRole(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException("Cette adresse email est déjà utilisée");
        }

        String hashedPassword = passwordEncoder.encode(password);
        User user = new User(name, email, hashedPassword, role);
        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        if (request == null) {
            throw new ValidationException("Données invalides", Map.of("body", "Le corps de la requête est obligatoire"));
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String name = validationService.validateAndNormalizeName(request.getName(), errors);
        String email = validationService.validateAndNormalizeEmail(request.getEmail(), errors);
        Role role = validationService.validateRole(request.getRole(), errors);

        String newRawPassword = null;
        if (request.isPasswordProvided()) {
            if (request.getPassword() == null) {
                errors.put("password", "Le mot de passe ne peut pas être null s'il est fourni");
            } else {
                newRawPassword = validationService.validatePassword(request.getPassword(), errors);
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Données invalides", errors);
        }

        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new EmailAlreadyUsedException("Cette adresse email est déjà utilisée");
        }

        existing.setName(name);
        existing.setEmail(email);
        existing.setRole(role);
        if (newRawPassword != null) {
            existing.setPassword(passwordEncoder.encode(newRawPassword));
        }

        User saved = userRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        userRepository.delete(existing);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
