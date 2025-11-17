package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.UserSession;
import com.kfokam48.signUpManager.repository.UserSessionRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionService {
    
    private final UserSessionRepository sessionRepository;
    
    @Transactional
    public UserSession createSession(Long userId, HttpServletRequest request) {
        UserSession session = new UserSession();
        session.setSessionId(UUID.randomUUID().toString());
        session.setUserId(userId);
        session.setIpAddress(getClientIp(request));
        session.setUserAgent(request.getHeader("User-Agent"));
        session.setDeviceInfo(extractDeviceInfo(request.getHeader("User-Agent")));
        
        sessionRepository.save(session);
        
        log.info("Session créée pour l'utilisateur {} depuis {}", userId, session.getIpAddress());
        return session;
    }
    
    @Transactional
    public void updateSessionActivity(String sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setLastActivity(LocalDateTime.now());
            sessionRepository.save(session);
        });
    }
    
    public List<UserSession> getActiveSessions(Long userId) {
        return sessionRepository.findByUserIdAndActiveTrue(userId);
    }
    
    public List<UserSession> getAllSessions(Long userId) {
        return sessionRepository.findByUserId(userId);
    }
    
    @Transactional
    public void revokeSession(String sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setActive(false);
            sessionRepository.save(session);
            log.info("Session révoquée: {}", sessionId);
        });
    }
    
    @Transactional
    public void revokeAllSessions(Long userId) {
        List<UserSession> sessions = sessionRepository.findByUserIdAndActiveTrue(userId);
        
        sessions.forEach(session -> session.setActive(false));
        sessionRepository.saveAll(sessions);
        
        log.info("Toutes les sessions révoquées pour l'utilisateur {}", userId);
    }
    
    @Transactional
    public void revokeAllSessionsExceptCurrent(Long userId, String currentSessionId) {
        List<UserSession> sessions = sessionRepository.findByUserIdAndActiveTrue(userId);
        
        sessions.stream()
            .filter(session -> !session.getSessionId().equals(currentSessionId))
            .forEach(session -> session.setActive(false));
        
        sessionRepository.saveAll(sessions);
        
        log.info("Toutes les sessions sauf la courante révoquées pour l'utilisateur {}", userId);
    }
    
    @Scheduled(cron = "0 0 * * * *") // Toutes les heures
    @Transactional
    public void cleanupInactiveSessions() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(7);
        sessionRepository.deleteByLastActivityBefore(threshold);
        log.info("Nettoyage des sessions inactives effectué");
    }
    
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
    
    private String extractDeviceInfo(String userAgent) {
        if (userAgent == null) return "Unknown";
        
        if (userAgent.contains("Mobile")) return "Mobile";
        if (userAgent.contains("Tablet")) return "Tablet";
        return "Desktop";
    }
}
