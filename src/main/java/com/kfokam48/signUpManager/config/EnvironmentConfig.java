package com.kfokam48.signUpManager.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class EnvironmentConfig {
    
    private final Environment environment;
    
    @PostConstruct
    public void validateEnvironment() {
        log.info("=== Validation des variables d'environnement ===");
        
        validateRequired("JWT_SECRET", "Clé secrète JWT");
        validateOptional("ADMIN_EMAIL", "Email administrateur");
        validateOptional("ADMIN_PASSWORD", "Mot de passe administrateur");
        
        log.info("=== Configuration validée avec succès ===");
    }
    
    private void validateRequired(String key, String description) {
        String value = environment.getProperty(key);
        if (value == null || value.isEmpty()) {
            log.error("❌ Variable requise manquante: {} ({})", key, description);
            throw new IllegalStateException("Variable d'environnement requise manquante: " + key);
        }
        log.info("✓ {} configuré", description);
    }
    
    private void validateOptional(String key, String description) {
        String value = environment.getProperty(key);
        if (value == null || value.isEmpty()) {
            log.warn("⚠ Variable optionnelle manquante: {} ({})", key, description);
        } else {
            log.info("✓ {} configuré", description);
        }
    }
}
