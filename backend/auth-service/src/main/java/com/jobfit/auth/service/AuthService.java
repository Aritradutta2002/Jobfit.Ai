package com.jobfit.auth.service;

import com.jobfit.auth.config.JwtTokenProvider;
import com.jobfit.auth.entity.User;
import com.jobfit.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTemplate<String, Object> redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder;

    private static final String REFRESH_TOKEN_PREFIX = "refresh:";

    @Transactional
    public Map<String, Object> registerWithEmail(String email, String password, String fullName) {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered");
        }
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .fullName(fullName)
                .authProvider("email")
                .isVerified(false)
                .build();
        user = userRepository.save(user);
        return generateTokenPair(user);
    }

    @Transactional
    public Map<String, Object> loginWithEmail(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }
        user.setLastLogin(Instant.now());
        userRepository.save(user);
        return generateTokenPair(user);
    }

    @Transactional
    public Map<String, Object> authenticateWithGoogle(String googleId, String email,
            String fullName, String picture) {
        User user = userRepository.findByGoogleId(googleId)
                .or(() -> userRepository.findByEmail(email))
                .map(existing -> {
                    existing.setGoogleId(googleId);
                    existing.setLastLogin(Instant.now());
                    if (picture != null)
                        existing.setProfilePicture(picture);
                    return userRepository.save(existing);
                })
                .orElseGet(() -> userRepository.save(User.builder()
                        .email(email).googleId(googleId).fullName(fullName)
                        .profilePicture(picture).authProvider("google").isVerified(true)
                        .build()));
        return generateTokenPair(user);
    }

    public Map<String, Object> refreshTokens(String refreshToken) {
        if (!jwtTokenProvider.isTokenValid(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }
        UUID userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        String storedToken = (String) redisTemplate.opsForValue()
                .get(REFRESH_TOKEN_PREFIX + userId);
        if (!refreshToken.equals(storedToken)) {
            throw new RuntimeException("Refresh token revoked");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return generateTokenPair(user);
    }

    public void logout(UUID userId) {
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
    }

    private Map<String, Object> generateTokenPair(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmail(), user.getFullName());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());
        // Store refresh token in Redis
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + user.getId(), refreshToken,
                jwtTokenProvider.getRefreshTokenExpiryMs(), TimeUnit.MILLISECONDS);
        return Map.of(
                "accessToken", accessToken,
                "refreshToken", refreshToken,
                "userId", user.getId().toString(),
                "email", user.getEmail(),
                "fullName", user.getFullName(),
                "profilePicture", user.getProfilePicture() != null ? user.getProfilePicture() : "");
    }
}
