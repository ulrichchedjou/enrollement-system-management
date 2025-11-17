package com.kfokam48.signUpManager.service;

import com.google.common.util.concurrent.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RateLimitService {
    
    private final ConcurrentHashMap<String, RateLimiter> limiters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> attemptCounts = new ConcurrentHashMap<>();
    
    private static final double LOGIN_RATE = 5.0; // 5 tentatives par seconde
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_MINUTES = 15;
    
    public boolean allowRequest(String identifier) {
        RateLimiter limiter = limiters.computeIfAbsent(
            identifier, 
            k -> RateLimiter.create(LOGIN_RATE)
        );
        
        boolean allowed = limiter.tryAcquire(1, TimeUnit.SECONDS);
        
        if (!allowed) {
            log.warn("Rate limit dépassé pour: {}", identifier);
        }
        
        return allowed;
    }
    
    public boolean isLocked(String identifier) {
        Integer attempts = attemptCounts.get(identifier);
        return attempts != null && attempts >= MAX_ATTEMPTS;
    }
    
    public void recordFailedAttempt(String identifier) {
        attemptCounts.merge(identifier, 1, Integer::sum);
        
        int attempts = attemptCounts.get(identifier);
        
        if (attempts >= MAX_ATTEMPTS) {
            log.warn("Compte verrouillé après {} tentatives: {}", attempts, identifier);
        }
    }
    
    public void resetAttempts(String identifier) {
        attemptCounts.remove(identifier);
        log.info("Compteur de tentatives réinitialisé pour: {}", identifier);
    }
    
    public int getRemainingAttempts(String identifier) {
        Integer attempts = attemptCounts.getOrDefault(identifier, 0);
        return Math.max(0, MAX_ATTEMPTS - attempts);
    }
}
