package com.techmarket.shop.config;

import com.techmarket.shop.domain.Role;
import com.techmarket.shop.domain.User;
import com.techmarket.shop.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin from ADMIN_EMAIL / ADMIN_PASSWORD so no password hash lives in the repo. */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder, AppProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = props.admin().email();
        String password = props.admin().password();
        if (password == null || password.isBlank()) {
            if (!users.existsByRole(Role.ADMIN)) {
                log.warn("No admin user exists. Set ADMIN_EMAIL and ADMIN_PASSWORD to create one.");
            }
            return;
        }
        if (users.existsByEmailIgnoreCase(email)) {
            return;
        }
        User admin = new User();
        admin.setName("Admin");
        admin.setEmail(email.toLowerCase());
        admin.setPassword(encoder.encode(password));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created admin user {}", email);
    }
}
