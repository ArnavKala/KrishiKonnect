package com.krishikonnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.krishikonnect.dto.AuthResponse;
import com.krishikonnect.dto.LoginRequest;
import com.krishikonnect.dto.SignupRequest;
import com.krishikonnect.entity.FarmerUser;
import com.krishikonnect.exception.AuthException;
import com.krishikonnect.repository.FarmerUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private FarmerUserRepository userRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(FarmerUserRepository.class);
        authService = new AuthService(userRepository);
    }

    @Test
    void signupHashesPasswordAndLoginVerifiesIt() {
        when(userRepository.existsByEmailIgnoreCase("ramesh@farm.in")).thenReturn(false);
        when(userRepository.save(any(FarmerUser.class))).thenAnswer(inv -> {
            FarmerUser u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse created = authService.signup(new SignupRequest(
                "Ramesh Gowda", "Ramesh@Farm.in", "9876543210", "secret123"));

        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.email()).isEqualTo("ramesh@farm.in");
        assertThat(created.fullName()).isEqualTo("Ramesh Gowda");

        // Capture saved passwordHash to verify login succeeds with matching password and fails with wrong password
        FarmerUser savedUser = FarmerUser.builder()
                .id(1L)
                .fullName("Ramesh Gowda")
                .email("ramesh@farm.in")
                .mobileNumber("9876543210")
                .build();
        when(userRepository.save(any(FarmerUser.class))).thenAnswer(inv -> {
            FarmerUser u = inv.getArgument(0);
            savedUser.setPasswordHash(u.getPasswordHash());
            return savedUser;
        });
        authService.signup(new SignupRequest("Ramesh Gowda", "ramesh@farm.in", "9876543210", "secret123"));
        assertThat(savedUser.getPasswordHash()).doesNotContain("secret123").contains(":");

        when(userRepository.findByEmailIgnoreCase("ramesh@farm.in")).thenReturn(Optional.of(savedUser));
        AuthResponse loggedIn = authService.login(new LoginRequest("ramesh@farm.in", "secret123"));
        assertThat(loggedIn.email()).isEqualTo("ramesh@farm.in");

        assertThatThrownBy(() -> authService.login(new LoginRequest("ramesh@farm.in", "wrongpass")))
                .isInstanceOf(AuthException.class)
                .hasFieldOrPropertyWithValue("errorCode", "INVALID_CREDENTIALS");
    }

    @Test
    void signupRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("dup@farm.in")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(
                new SignupRequest("Test Farmer", "dup@farm.in", "9999999999", "secret123")))
                .isInstanceOf(AuthException.class)
                .hasFieldOrPropertyWithValue("errorCode", "EMAIL_ALREADY_REGISTERED");
    }
}
