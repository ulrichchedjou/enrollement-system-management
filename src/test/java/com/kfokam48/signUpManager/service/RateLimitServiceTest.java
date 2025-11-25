package com.kfokam48.signUpManager.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {
    
    @Mock
    private RedisTemplate<String, String> redisTemplate;
    
    @Mock
    private ValueOperations<String, String> valueOperations;
    
    private RateLimitService rateLimitService;
    
    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        rateLimitService = new RateLimitService(redisTemplate);
        
        // Initialize configuration properties using reflection
        ReflectionTestUtils.setField(rateLimitService, "authMaxRequests", 5);
        ReflectionTestUtils.setField(rateLimitService, "authWindowSeconds", 60);
        ReflectionTestUtils.setField(rateLimitService, "registerMaxRequests", 3);
        ReflectionTestUtils.setField(rateLimitService, "registerWindowSeconds", 60);
        ReflectionTestUtils.setField(rateLimitService, "uploadMaxRequests", 10);
        ReflectionTestUtils.setField(rateLimitService, "uploadWindowSeconds", 3600);
        ReflectionTestUtils.setField(rateLimitService, "defaultMaxRequests", 100);
        ReflectionTestUtils.setField(rateLimitService, "defaultWindowSeconds", 60);
        ReflectionTestUtils.setField(rateLimitService, "adminExemptionEnabled", true);
        ReflectionTestUtils.setField(rateLimitService, "adminLimitMultiplier", 10);
    }
    
    @Test
    void allowRequest_FirstRequest_ShouldAllow() {
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(redisTemplate.expire(anyString(), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(true);
        
        boolean allowed = rateLimitService.allowRequest("test-client", "/api/test");
        
        assertTrue(allowed);
        verify(redisTemplate).expire(anyString(), anyLong(), eq(TimeUnit.SECONDS));
    }
    
    @Test
    void allowRequest_ExceedsLimit_ShouldDeny() {
        when(valueOperations.increment(anyString())).thenReturn(101L);
        
        boolean allowed = rateLimitService.allowRequest("test-client", "/api/test");
        
        assertFalse(allowed);
    }
    
    @Test
    void allowRequest_AuthEndpoint_ShouldUseCorrectLimit() {
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(redisTemplate.expire(anyString(), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(true);
        
        boolean allowed = rateLimitService.allowRequest("test-client", "/api/auth/login");
        
        assertTrue(allowed);
        verify(valueOperations).increment(contains("/api/auth/login"));
    }
    
    @Test
    void recordFailedAttempt_ShouldIncrementCounter() {
        String identifier = "test@example.com";
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(valueOperations.get(anyString())).thenReturn("1");
        
        rateLimitService.recordFailedAttempt(identifier);
        
        assertEquals(4, rateLimitService.getRemainingAttempts(identifier));
    }
    
    @Test
    void isLocked_AfterMaxAttempts_ShouldReturnTrue() {
        String identifier = "test@example.com";
        when(valueOperations.get(anyString())).thenReturn("5");
        
        assertTrue(rateLimitService.isLocked(identifier));
    }
    
    @Test
    void resetAttempts_ShouldClearCounter() {
        String identifier = "test@example.com";
        when(redisTemplate.delete(anyString())).thenReturn(true);
        
        rateLimitService.resetAttempts(identifier);
        
        verify(redisTemplate).delete(contains("failed_attempts:"));
    }
    
    @Test
    void getRemainingAttempts_WithNoAttempts_ShouldReturn5() {
        when(valueOperations.get(anyString())).thenReturn(null);
        
        int remaining = rateLimitService.getRemainingAttempts("new@example.com");
        
        assertEquals(5, remaining);
    }
}
