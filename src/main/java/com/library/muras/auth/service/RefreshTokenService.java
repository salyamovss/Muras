package com.library.muras.auth.service;

import com.library.muras.auth.dal.entity.RefreshToken;
import com.library.muras.auth.dal.entity.User;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.auth.dal.repository.RefreshTokenRepository;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.dal.dto.response.RefreshResponse;
import com.library.muras.common.security.UserDetailsImpl;
import com.library.muras.catalog.exception.InvalidRefreshTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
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

    // noRollbackFor: при повторном использовании токена отзыв всех токенов должен сохраниться
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RefreshResponse rotate(String originalToken) {
        if (originalToken == null || originalToken.isBlank()) {
            throw new InvalidRefreshTokenException("Invalid refresh token");
        }

        String tokenHash = hash(originalToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException("Invalid refresh token"));
        User user = stored.getUser();

        if (stored.isRevoked()) {
            // токен уже использован: возможно, он украден, закрываем все сессии пользователя
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw new InvalidRefreshTokenException("Invalid refresh token");
        }
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidRefreshTokenException("Token Session Expired");
        }

        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        if (!userDetails.isEnabled()) {
            throw new InvalidRefreshTokenException("Account disabled");
        }

        // атомарно: если другой запрос успел раньше, вернётся 0
        if (refreshTokenRepository.revokeByHash(tokenHash) == 0) {
            throw new InvalidRefreshTokenException("Invalid refresh token");
        }

        return issue(userDetails);
    }

    @Transactional
    public RefreshResponse issue(UserDetailsImpl userDetails) {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
        String newRefresh = createRefreshToken(userDetails.getId());
        String accessToken = jwtService.generateToken(authentication);
        return new RefreshResponse(accessToken, newRefresh);
    }

    @Transactional
    public void revokeRefreshToken(String originalToken) {
        if (originalToken == null || originalToken.isBlank()) {
            return;
        }
        refreshTokenRepository.revokeByHash(hash(originalToken));
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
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
}