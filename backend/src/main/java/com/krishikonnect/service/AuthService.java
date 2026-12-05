package com.krishikonnect.service;

import com.krishikonnect.dto.AuthResponse;
import com.krishikonnect.dto.LoginRequest;
import com.krishikonnect.dto.SignupRequest;
import com.krishikonnect.entity.FarmerUser;
import com.krishikonnect.exception.AuthException;
import com.krishikonnect.repository.FarmerUserRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final FarmerUserRepository userRepository;

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new AuthException("EMAIL_ALREADY_REGISTERED",
                    "An account with this email already exists. Please log in instead.",
                    HttpStatus.CONFLICT);
        }

        FarmerUser user = FarmerUser.builder()
                .fullName(request.fullName().trim())
                .email(email)
                .mobileNumber(request.mobileNumber().trim())
                .passwordHash(hashPassword(request.password()))
                .build();

        FarmerUser saved = userRepository.save(user);
        log.info("Registered new farmer user id={}, email='{}'", saved.getId(), saved.getEmail());

        return new AuthResponse(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getMobileNumber(),
                "Account created successfully.");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        FarmerUser user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AuthException("INVALID_CREDENTIALS",
                        "No account found with this email. Please create an account first.",
                        HttpStatus.UNAUTHORIZED));

        if (!verifyPassword(request.password(), user.getPasswordHash())) {
            throw new AuthException("INVALID_CREDENTIALS",
                    "Invalid password. Please check your password and try again.",
                    HttpStatus.UNAUTHORIZED);
        }

        log.info("Authenticated farmer user id={}, email='{}'", user.getId(), user.getEmail());
        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobileNumber(),
                "Login successful.");
    }

    private String hashPassword(String rawPassword) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    private boolean verifyPassword(String rawPassword, String storedHash) {
        if (storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        byte[] actual = pbkdf2(rawPassword.toCharArray(), salt);
        return MessageDigest.isEqual(expected, actual);
    }

    private byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Password hashing failed", ex);
        }
    }
}
