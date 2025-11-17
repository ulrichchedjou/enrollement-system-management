package com.kfokam48.signUpManager.config;

import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeDefaultAdmin();
    }

    private void initializeDefaultAdmin() {
        String adminEmail = System.getenv("ADMIN_EMAIL");
        String adminPassword = System.getenv("ADMIN_PASSWORD");
        
        if (adminEmail == null || adminPassword == null) {
            log.warn("Variables d'environnement ADMIN_EMAIL et ADMIN_PASSWORD non définies. Admin par défaut non créé.");
            return;
        }
        
        if (!userRepository.existsByEmail(adminEmail)) {
            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(User.Role.ADMIN);
            admin.setEnabled(true);
            
            userRepository.save(admin);
            log.info("Admin par défaut créé avec l'email: {}", adminEmail);
        } else {
            log.info("Admin par défaut existe déjà");
        }
    }
}