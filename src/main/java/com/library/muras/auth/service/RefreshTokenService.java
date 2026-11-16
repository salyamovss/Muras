package com.library.muras.auth.service;

import com.library.muras.auth.entity.RefreshToken;
import com.library.muras.auth.entity.User;
import com.library.muras.common.jwt.JwtService;
import com.library.muras.auth.repository.RefreshTokenRepository;
import com.library.muras.auth.repository.UserRepository;
import com.library.muras.auth.dto.response.RefreshResponse;
import com.library.muras.common.security.UserDetailsImpl;
import com.library.muras.common.exception.InvalidRefreshTokenException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    @Value("${jwt.refreshExpirationMs}")
    private Long refreshTokenDurationMs;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom;
    private final JwtService jwtService;

    @Transactional
    public String createRefreshToken(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
        String originalToken = generateValue();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(originalToken));
        refreshToken.setRevoked(false);
        refreshToken.setCreatedAt(Instant.now());
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshTokenRepository.save(refreshToken);
        return originalToken;
    }

    private String generateValue() {
        byte[] bytes = new byte[64];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }

    public RefreshToken validateRefreshToken(String originalToken) {
        String hashToken = hash(originalToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHashAndRevokedFalse(hashToken).orElseThrow();
        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidRefreshTokenException("Token Session Expired");
        }
        return refreshToken;
    }

    @Transactional
    public void revokeRefreshToken(String originalToken) {
        refreshTokenRepository.findByTokenHashAndRevokedFalse(hash(originalToken))
                .ifPresent(stored -> {
                    stored.setRevoked(true);
                    refreshTokenRepository.save(stored);
                });
    }

    @Transactional
    public RefreshResponse rotate(String originalToken) {
        RefreshToken stored = validateRefreshToken(originalToken);
        stored.setRevoked(true);
        User user = stored.getUser();
        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        String refresh = createRefreshToken(userDetails.getId());
        String accessToken = jwtService.generateToken(usernamePasswordAuthenticationToken);
        return new RefreshResponse(accessToken, refresh);
    }
}