package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.StatutInscription;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Service
@Slf4j
public class AuditService {
    
    private final Map<String, Integer> loginAttempts = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lastAttempt = new ConcurrentHashMap<>();
    
    public void logStatusChange(Long inscriptionId, StatutInscription oldStatus, StatutInscription newStatus) {
        String user = getCurrentUser();
        log.info("AUDIT: Utilisateur {} a changé le statut de l'inscription {} de {} à {} à {}", 
            user, inscriptionId, oldStatus, newStatus, LocalDateTime.now());
    }
    
    public void logLoginAttempt(String email, boolean success) {
        if (success) {
            loginAttempts.remove(email);
            lastAttempt.remove(email);
            log.info("AUDIT: Connexion réussie pour {}", email);
        } else {
            loginAttempts.merge(email, 1, Integer::sum);
            lastAttempt.put(email, LocalDateTime.now());
            log.warn("AUDIT: Tentative de connexion échouée pour {} (tentative {})", 
                email, loginAttempts.get(email));
        }
    }
    
    public boolean isAccountLocked(String email) {
        Integer attempts = loginAttempts.get(email);
        LocalDateTime last = lastAttempt.get(email);
        
        if (attempts != null && attempts >= 5 && last != null) {
            return last.isAfter(LocalDateTime.now().minusMinutes(15));
        }
        return false;
    }
    
    public void logSecurityIncident(String incidentType, String userId, Map<String, Object> details) {
        log.error("SECURITY INCIDENT: Type={}, User={}, Details={}, Time={}", 
            incidentType, userId, details, LocalDateTime.now());
    }
    
    private String getCurrentUser() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "SYSTEM";
        }
    }
}