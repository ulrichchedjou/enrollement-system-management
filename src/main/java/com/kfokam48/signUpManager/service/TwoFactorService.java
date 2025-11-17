package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.TwoFactorAuth;
import com.kfokam48.signUpManager.repository.TwoFactorAuthRepository;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TwoFactorService {
    
    private final TwoFactorAuthRepository twoFactorAuthRepository;
    private final GoogleAuthenticator googleAuthenticator = new GoogleAuthenticator();
    private final SecureRandom secureRandom = new SecureRandom();
    
    @Transactional
    public String generateSecret(Long userId) {
        GoogleAuthenticatorKey key = googleAuthenticator.createCredentials();
        String secret = key.getKey();
        
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElse(new TwoFactorAuth());
        
        twoFactorAuth.setUserId(userId);
        twoFactorAuth.setSecret(secret);
        twoFactorAuth.setEnabled(false);
        
        twoFactorAuthRepository.save(twoFactorAuth);
        
        log.info("Secret 2FA généré pour l'utilisateur {}", userId);
        return secret;
    }
    
    public boolean validateCode(Long userId, String code) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        return googleAuthenticator.authorize(twoFactorAuth.getSecret(), Integer.parseInt(code));
    }
    
    @Transactional
    public List<String> generateBackupCodes(Long userId) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        List<String> backupCodes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            backupCodes.add(generateBackupCode());
        }
        
        twoFactorAuth.setBackupCodes(backupCodes);
        twoFactorAuthRepository.save(twoFactorAuth);
        
        log.info("Codes de secours générés pour l'utilisateur {}", userId);
        return backupCodes;
    }
    
    @Transactional
    public boolean validateBackupCode(Long userId, String code) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        if (twoFactorAuth.getBackupCodes().contains(code) && 
            !twoFactorAuth.getUsedBackupCodes().contains(code)) {
            
            twoFactorAuth.getUsedBackupCodes().add(code);
            twoFactorAuthRepository.save(twoFactorAuth);
            
            log.info("Code de secours utilisé pour l'utilisateur {}", userId);
            return true;
        }
        
        return false;
    }
    
    @Transactional
    public void enable2FA(Long userId) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        twoFactorAuth.setEnabled(true);
        twoFactorAuthRepository.save(twoFactorAuth);
        
        log.info("2FA activé pour l'utilisateur {}", userId);
    }
    
    @Transactional
    public void disable2FA(Long userId) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        twoFactorAuth.setEnabled(false);
        twoFactorAuthRepository.save(twoFactorAuth);
        
        log.info("2FA désactivé pour l'utilisateur {}", userId);
    }
    
    public boolean is2FAEnabled(Long userId) {
        return twoFactorAuthRepository.findByUserId(userId)
            .map(TwoFactorAuth::isEnabled)
            .orElse(false);
    }
    
    private String generateBackupCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            code.append(secureRandom.nextInt(10));
        }
        return code.toString();
    }
    
    public String getQRCodeUrl(Long userId, String email) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("2FA non configuré"));
        
        String issuer = "SignUpManager";
        return String.format(
            "otpauth://totp/%s:%s?secret=%s&issuer=%s",
            issuer, email, twoFactorAuth.getSecret(), issuer
        );
    }
}
