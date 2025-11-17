package com.kfokam48.signUpManager.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {
    
    private RateLimitService rateLimitService;
    
    @BeforeEach
    void setUp() {
        rateLimitService = new RateLimitService();
    }
    
    @Test
    void allowRequest_FirstRequest_ShouldAllow() {
        boolean allowed = rateLimitService.allowRequest("test@example.com");
        
        assertTrue(allowed);
    }
    
    @Test
    void recordFailedAttempt_ShouldIncrementCounter() {
        String identifier = "test@example.com";
        
        rateLimitService.recordFailedAttempt(identifier);
        
        assertEquals(4, rateLimitService.getRemainingAttempts(identifier));
    }
    
    @Test
    void isLocked_AfterMaxAttempts_ShouldReturnTrue() {
        String identifier = "test@example.com";
        
        for (int i = 0; i < 5; i++) {
            rateLimitService.recordFailedAttempt(identifier);
        }
        
        assertTrue(rateLimitService.isLocked(identifier));
    }
    
    @Test
    void resetAttempts_ShouldClearCounter() {
        String identifier = "test@example.com";
        
        rateLimitService.recordFailedAttempt(identifier);
        rateLimitService.resetAttempts(identifier);
        
        assertEquals(5, rateLimitService.getRemainingAttempts(identifier));
    }
    
    @Test
    void getRemainingAttempts_WithNoAttempts_ShouldReturn5() {
        int remaining = rateLimitService.getRemainingAttempts("new@example.com");
        
        assertEquals(5, remaining);
    }
}
