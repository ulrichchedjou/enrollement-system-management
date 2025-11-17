package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.PasswordHistory;
import com.kfokam48.signUpManager.repository.PasswordHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordPolicyService {
    
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    
    private static final int MIN_LENGTH = 12;
    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[!@#$%^&*(),.?\":{}|<>]");
    
    public ValidationResult validatePassword(String password) {
        ValidationResult result = new ValidationResult();
        
        if (password == null || password.length() < MIN_LENGTH) {
            result.addError("Le mot de passe doit contenir au moins " + MIN_LENGTH + " caractères");
        }
        
        if (!UPPERCASE.matcher(password).find()) {
            result.addError("Le mot de passe doit contenir au moins une majuscule");
        }
        
        if (!LOWERCASE.matcher(password).find()) {
            result.addError("Le mot de passe doit contenir au moins une minuscule");
        }
        
        if (!DIGIT.matcher(password).find()) {
            result.addError("Le mot de passe doit contenir au moins un chiffre");
        }
        
        if (!SPECIAL.matcher(password).find()) {
            result.addError("Le mot de passe doit contenir au moins un caractère spécial");
        }
        
        if (containsCommonPatterns(password)) {
            result.addError("Le mot de passe contient des motifs trop courants");
        }
        
        return result;
    }
    
    @Transactional
    public boolean isPasswordReused(Long userId, String newPassword) {
        List<PasswordHistory> history = passwordHistoryRepository
            .findTop5ByUserIdOrderByChangedAtDesc(userId);
        
        for (PasswordHistory entry : history) {
            if (passwordEncoder.matches(newPassword, entry.getPasswordHash())) {
                log.warn("Tentative de réutilisation d'un ancien mot de passe pour l'utilisateur {}", userId);
                return true;
            }
        }
        
        return false;
    }
    
    @Transactional
    public void savePasswordHistory(Long userId, String passwordHash) {
        PasswordHistory history = new PasswordHistory();
        history.setUserId(userId);
        history.setPasswordHash(passwordHash);
        
        passwordHistoryRepository.save(history);
        
        log.info("Mot de passe sauvegardé dans l'historique pour l'utilisateur {}", userId);
    }
    
    private boolean containsCommonPatterns(String password) {
        String lowerPassword = password.toLowerCase();
        
        String[] commonPatterns = {
            "password", "123456", "qwerty", "admin", "letmein",
            "welcome", "monkey", "dragon", "master", "sunshine"
        };
        
        for (String pattern : commonPatterns) {
            if (lowerPassword.contains(pattern)) {
                return true;
            }
        }
        
        return false;
    }
    
    public static class ValidationResult {
        private final List<String> errors = new java.util.ArrayList<>();
        
        public void addError(String error) {
            errors.add(error);
        }
        
        public boolean isValid() {
            return errors.isEmpty();
        }
        
        public List<String> getErrors() {
            return errors;
        }
    }
}
