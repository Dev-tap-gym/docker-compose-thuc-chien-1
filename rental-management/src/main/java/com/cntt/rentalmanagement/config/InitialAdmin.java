package com.cntt.rentalmanagement.config;

import com.cntt.rentalmanagement.domain.enums.AuthProvider;
import com.cntt.rentalmanagement.domain.enums.RoleName;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.repository.RoleRepository;
import com.cntt.rentalmanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class InitialAdmin implements ApplicationRunner {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final Environment env;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = env.getProperty("ADMIN_EMAIL", "").trim();
        String password = env.getProperty("ADMIN_PASSWORD", "");
        if (email.isEmpty() && password.isEmpty()) return;
        if (users.existsByRoles_Name(RoleName.ROLE_ADMIN)) return;
        if (!email.matches("[^@\\s]+@[^@\\s]+") || password.isBlank() || password.length() < 14
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Set ADMIN_EMAIL and ADMIN_PASSWORD (14 characters minimum, 72 bytes maximum).");
        }
        if (users.existsByEmail(email)) {
            throw new IllegalStateException("Use a new ADMIN_EMAIL. Existing accounts are never promoted automatically.");
        }
        User user = new User();
        user.setEmail(email);
        user.setName("Quản trị viên");
        user.setProvider(AuthProvider.local);
        user.setIsConfirmed(true);
        user.setEmailVerified(true);
        user.setIsLocked(false);
        user.setPassword(passwords.encode(password));
        user.setRoles(Set.of(roles.findByName(RoleName.ROLE_ADMIN).orElseThrow()));
        users.save(user);
    }
}
