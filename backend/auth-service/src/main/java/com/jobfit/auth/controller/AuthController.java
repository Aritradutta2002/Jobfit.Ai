package com.jobfit.auth.controller;

import com.jobfit.auth.config.JwtTokenProvider;
import com.jobfit.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req,
            HttpServletResponse response) {
        Map<String, Object> tokens = authService.registerWithEmail(
                req.getEmail(), req.getPassword(), req.getFullName());
        setRefreshCookie(response, (String) tokens.get("refreshToken"));
        return ResponseEntity.ok(Map.of(
                "success", true,
                "accessToken", tokens.get("accessToken"),
                "user", Map.of(
                        "id", tokens.get("userId"),
                        "email", tokens.get("email"),
                        "fullName", tokens.get("fullName"),
                        "profilePicture", tokens.get("profilePicture"))));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req,
            HttpServletResponse response) {
        Map<String, Object> tokens = authService.loginWithEmail(req.getEmail(), req.getPassword());
        setRefreshCookie(response, (String) tokens.get("refreshToken"));
        return ResponseEntity.ok(Map.of(
                "success", true,
                "accessToken", tokens.get("accessToken"),
                "user", Map.of(
                        "id", tokens.get("userId"),
                        "email", tokens.get("email"),
                        "fullName", tokens.get("fullName"),
                        "profilePicture", tokens.get("profilePicture"))));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = extractRefreshCookie(request);
        if (refreshToken == null) {
            return ResponseEntity.status(401).body(Map.of("error", "No refresh token"));
        }
        Map<String, Object> tokens = authService.refreshTokens(refreshToken);
        setRefreshCookie(response, (String) tokens.get("refreshToken"));
        return ResponseEntity.ok(Map.of("accessToken", tokens.get("accessToken")));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response,
            @AuthenticationPrincipal UUID userId) {
        if (userId != null) {
            authService.logout(userId);
        }
        clearRefreshCookie(response);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/google/callback")
    public ResponseEntity<?> googleCallback(@AuthenticationPrincipal OAuth2User oAuth2User,
            HttpServletResponse response) {
        if (oAuth2User == null) {
            return ResponseEntity.status(401).body(Map.of("error", "OAuth failed"));
        }
        String googleId = oAuth2User.getAttribute("sub");
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");

        Map<String, Object> tokens = authService.authenticateWithGoogle(googleId, email, name, picture);
        setRefreshCookie(response, (String) tokens.get("refreshToken"));
        return ResponseEntity.ok(Map.of(
                "success", true,
                "accessToken", tokens.get("accessToken"),
                "user", Map.of(
                        "id", tokens.get("userId"),
                        "email", tokens.get("email"),
                        "fullName", tokens.get("fullName"),
                        "profilePicture", tokens.get("profilePicture"))));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }
        String token = authHeader.substring(7);
        var claims = jwtTokenProvider.validateToken(token);
        return ResponseEntity.ok(Map.of(
                "id", claims.getSubject(),
                "email", claims.get("email"),
                "fullName", claims.get("name")));
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private void setRefreshCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie("refresh_token", refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // set true in prod
        cookie.setPath("/api/auth/refresh");
        cookie.setMaxAge(60 * 60 * 24 * 7); // 7 days
        response.addCookie(cookie);
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("refresh_token", "");
        cookie.setHttpOnly(true);
        cookie.setPath("/api/auth/refresh");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null)
            return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "refresh_token".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst().orElse(null);
    }

    // ─── Request DTOs ──────────────────────────────────────────────────────────

    @Data
    public static class RegisterRequest {
        @Email
        @NotBlank
        private String email;
        @NotBlank
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String password;
        @NotBlank
        private String fullName;
    }

    @Data
    public static class LoginRequest {
        @Email
        @NotBlank
        private String email;
        @NotBlank
        private String password;
    }
}
