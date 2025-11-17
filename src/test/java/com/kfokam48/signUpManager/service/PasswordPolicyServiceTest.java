package com.kfokam48.signUpManager.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.kfokam48.signUpManager.repository.PasswordHistoryRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class PasswordPolicyServiceTest {
    
    @Mock
    private PasswordHistoryRepository passwordHistoryRepository;
    
    @Mock
    private PasswordEncoder passwordEncoder;
    
    @InjectMocks
    private PasswordPolicyService passwordPolicyService;
    
    @Test
    void validatePassword_WithValidPassword_ShouldPass() {
        String validPassword = "SecurePass123!@#";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(validPassword);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    void validatePassword_WithShortPassword_ShouldFail() {
        String shortPassword = "Short1!";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(shortPassword);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("12 caractères")));
    }
    
    @Test
    void validatePassword_WithoutUppercase_ShouldFail() {
        String noUppercase = "securepass123!@#";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(noUppercase);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("majuscule")));
    }
    
    @Test
    void validatePassword_WithoutLowercase_ShouldFail() {
        String noLowercase = "SECUREPASS123!@#";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(noLowercase);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("minuscule")));
    }
    
    @Test
    void validatePassword_WithoutDigit_ShouldFail() {
        String noDigit = "SecurePass!@#";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(noDigit);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("chiffre")));
    }
    
    @Test
    void validatePassword_WithoutSpecialChar_ShouldFail() {
        String noSpecial = "SecurePass123";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(noSpecial);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("caractère spécial")));
    }
    
    @Test
    void validatePassword_WithCommonPattern_ShouldFail() {
        String commonPattern = "Password123!@#";
        
        PasswordPolicyService.ValidationResult result = passwordPolicyService.validatePassword(commonPattern);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("motifs trop courants")));
    }
}
