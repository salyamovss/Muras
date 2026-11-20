package com.library.muras.auth.service;

import com.library.muras.auth.dal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;

    @Transactional
    public void recordFailure(String username) {
        userRepository.findByUsernameIgnoreCase(username.trim()).ifPresent(user -> {
            Instant now = Instant.now();
            if (user.getLockedUntil() != null && user.getLockedUntil().isBefore(now)) {
                user.setLockedUntil(null);
                user.setFailedAttempts(0);
            }
            int attempts = user.getFailedAttempts() + 1;
            if (attempts >= MAX_ATTEMPTS) {
                user.setLockedUntil(now.plus(LOCK_DURATION));
                user.setFailedAttempts(0);
            } else {
                user.setFailedAttempts(attempts);
            }
        });
    }

    @Transactional
    public void recordSuccess(String username) {
        userRepository.findByUsernameIgnoreCase(username.trim()).ifPresent(user -> {
            if (user.getFailedAttempts() != 0 || user.getLockedUntil() != null) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
            }
        });
    }
}