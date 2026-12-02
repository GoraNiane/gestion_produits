package com.projet.tp_test.config;

import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import com.projet.tp_test.repository.UserRepository;
import com.projet.tp_test.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminRunnerTest {

    @Mock
    private UserRepository userRepository;

    private ValidationService validationService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
        passwordEncoder = new BCryptPasswordEncoder();
    }

    @Test
    void run_createsFirstAdminWhenNoneExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        BootstrapAdminRunner runner = new BootstrapAdminRunner(
                userRepository,
                validationService,
                passwordEncoder,
                "  Admin Principal  ",
                "  ADMIN@Example.COM ",
                "AdminPass123!"
        );

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Admin Principal");
        assertThat(saved.getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getPassword()).isNotEqualTo("AdminPass123!");
        assertThat(passwordEncoder.matches("AdminPass123!", saved.getPassword())).isTrue();
    }

    @Test
    void run_doesNothingWhenAdminAlreadyExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        BootstrapAdminRunner runner = new BootstrapAdminRunner(
                userRepository,
                validationService,
                passwordEncoder,
                "Autre Admin",
                "other@example.com",
                "OtherPass123!"
        );

        runner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void run_stopsWithExplicitMessageIfEmailAlreadyUsedByUser() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        BootstrapAdminRunner runner = new BootstrapAdminRunner(
                userRepository,
                validationService,
                passwordEncoder,
                "Admin Initial",
                "ALICE@example.com",
                "AdminPass123!"
        );

        assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("déjà attribuée");

        verify(userRepository, never()).save(any());
    }

    @Test
    void run_stopsWhenBootstrapVariablesAreMissingOrInvalid() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        BootstrapAdminRunner runner = new BootstrapAdminRunner(
                userRepository,
                validationService,
                passwordEncoder,
                "A",
                "invalid-email",
                "short"
        );

        assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_ADMIN_");

        verify(userRepository, never()).save(any());
    }
}
