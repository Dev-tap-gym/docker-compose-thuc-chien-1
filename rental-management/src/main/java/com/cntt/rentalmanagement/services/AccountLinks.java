package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import static java.nio.charset.StandardCharsets.UTF_8;

@Service
@RequiredArgsConstructor
public class AccountLinks {
    public enum Purpose {
        CONFIRM(Duration.ofHours(24)), RESET(Duration.ofMinutes(15));

        private final Duration ttl;
        Purpose(Duration ttl) { this.ttl = ttl; }
    }

    private final UserRepository users;
    private final SecureRandom random = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    public String issue(User user, Purpose purpose) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = ENCODER.encodeToString(bytes);
        user.setEmailTokenHash(hash(purpose, token));
        user.setEmailTokenExpiresAt(Instant.now().plus(purpose.ttl));
        return token;
    }

    // Hold the row lock until the caller commits the account change.
    @Transactional(propagation = Propagation.MANDATORY)
    public User consume(String token, Purpose purpose) {
        if (token == null || token.length() != 43) throw invalid();
        User user = users.findByEmailTokenHash(hash(purpose, token)).orElseThrow(AccountLinks::invalid);
        if (user.getEmailTokenExpiresAt() == null || !user.getEmailTokenExpiresAt().isAfter(Instant.now())
                || Boolean.TRUE.equals(user.getIsLocked())) throw invalid();
        user.setEmailTokenHash(null);
        user.setEmailTokenExpiresAt(null);
        return user;
    }

    private static String hash(Purpose purpose, String token) {
        try {
            byte[] bytes = (purpose.name() + ":" + token).getBytes(UTF_8);
            return ENCODER.encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static BadRequestException invalid() {
        return new BadRequestException("Liên kết đã hết hạn hoặc không còn hợp lệ.");
    }
}
