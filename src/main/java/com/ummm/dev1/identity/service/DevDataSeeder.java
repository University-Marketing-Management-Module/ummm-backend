package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.entity.Role;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.RoleRepository;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** LOCAL DEVELOPMENT ONLY: creates one admin user. Set ummm.seed.enabled=false in any shared or real environment. */
@Component
public class DevDataSeeder implements CommandLineRunner {
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final boolean enabled;
    private final String email;
    private final String password;

    public DevDataSeeder(UserAccountRepository users, RoleRepository roles, PasswordEncoder encoder,
                         @Value("${ummm.seed.enabled:true}") boolean enabled,
                         @Value("${ummm.seed.admin-email:admin@ummm.test}") String email,
                         @Value("${ummm.seed.admin-password:ChangeMe@123}") String password) {
        this.users = users; this.roles = roles; this.encoder = encoder;
        this.enabled = enabled; this.email = email; this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled || users.existsByEmailIgnoreCase(email)) return;
        Role admin = roles.findByCode("ADMIN").orElseThrow(() -> new IllegalStateException("Role ADMIN missing: did V104 run?"));
        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(password));
        user.setFullName("Test Administrator");
        user.setUserType("STAFF");
        user.getRoles().add(admin);
        users.save(user);
    }
}