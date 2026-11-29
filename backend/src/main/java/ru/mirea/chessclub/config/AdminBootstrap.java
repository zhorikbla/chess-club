package ru.mirea.chessclub.config;

import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.ClubRole;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminName;
    private final String temporaryPassword;

    public AdminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.email}") String adminEmail,
            @Value("${app.bootstrap.name}") String adminName,
            @Value("${app.bootstrap.password}") String temporaryPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminName = adminName;
        this.temporaryPassword = temporaryPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserEntity admin = userRepository
                .findByEmailIgnoreCase(adminEmail)
                .orElseGet(this::createAdmin);

        if (admin.getRole() != ClubRole.ADMIN) {
            throw new IllegalStateException(
                    "Bootstrap email должен принадлежать администратору"
            );
        }

        if (admin.getPasswordHash() == null) {
            admin.setPasswordHash(
                    passwordEncoder.encode(temporaryPassword)
            );
            admin.setMustChangePassword(true);
            userRepository.save(admin);
        }
    }

    private UserEntity createAdmin() {
        UserEntity admin = new UserEntity(
                adminName,
                adminEmail,
                ClubRole.ADMIN,
                1200,
                passwordEncoder.encode(temporaryPassword),
                Set.of(AccessRole.ADMIN)
        );

        return userRepository.save(admin);
    }
}