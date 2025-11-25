package com.kfokam48.signUpManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class RateLimitService {
    
    private final RedisTemplate<String, String> redisTemplate;
    
    // Configuration properties with defaults
    @Value("${app.ratelimit.auth.max-requests:5}")
    private int authMaxRequests;
    
    @Value("${app.ratelimit.auth.window-seconds:60}")
    private int authWindowSeconds;
    
    @Value("${app.ratelimit.register.max-requests:3}")
    private int registerMaxRequests;
    
    @Value("${app.ratelimit.register.window-seconds:60}")
    private int registerWindowSeconds;
    
    @Value("${app.ratelimit.upload.max-requests:10}")
    private int uploadMaxRequests;
    
    @Value("${app.ratelimit.upload.window-seconds:3600}")
    private int uploadWindowSeconds;
    
    @Value("${app.ratelimit.default.max-requests:100}")
    private int defaultMaxRequests;
    
    @Value("${app.ratelimit.default.window-seconds:60}")
    private int defaultWindowSeconds;
    
    @Value("${app.ratelimit.admin.enabled:true}")
    private boolean adminExemptionEnabled;
    
    @Value("${app.ratelimit.admin.multiplier:10}")
    private int adminLimitMultiplier;
    
    private static final String DEFAULT_ENDPOINT = "default";
    private static final String FAILED_ATTEMPTS_PREFIX = "failed_attempts:";
    private static final String RATE_LIMIT_PREFIX = "rate_limit:";
    private static final int MAX_FAILED_ATTEMPTS = 5;
    
    /**
     * Check if a request should be allowed based on rate limits
     * 
     * @param clientKey Unique identifier for the client (IP + user ID)
     * @param endpoint The endpoint being accessed
     * @return true if request is allowed, false if rate limit exceeded
     */
    public boolean allowRequest(String clientKey, String endpoint) {
        boolean isAdmin = isAdminUser();
        RateLimitConfig config = getConfigForEndpoint(endpoint);
        
        // Apply admin exemptions if enabled
        if (isAdmin && adminExemptionEnabled) {
            // Admins get higher limits (multiplied by adminLimitMultiplier)
            config = new RateLimitConfig(
                config.maxRequests() * adminLimitMultiplier,
                config.windowSeconds()
            );
            log.debug("Admin user detected, applying higher rate limit: {} requests per {} seconds", 
                config.maxRequests(), config.windowSeconds());
        }
        
        String redisKey = buildRedisKey(endpoint, clientKey);
        
        try {
            // Increment the counter atomically
            Long currentCount = redisTemplate.opsForValue().increment(redisKey);
            
            if (currentCount == null) {
                log.error("Failed to increment rate limit counter for key: {}", redisKey);
                // Fail open - allow request if Redis fails
                return true;
            }
            
            // Set expiration on first request to ensure automatic counter expiration
            if (currentCount == 1) {
                Boolean expirationSet = redisTemplate.expire(redisKey, config.windowSeconds(), TimeUnit.SECONDS);
                if (Boolean.FALSE.equals(expirationSet)) {
                    log.warn("Failed to set expiration for rate limit key: {}", redisKey);
                }
            }
            
            boolean allowed = currentCount <= config.maxRequests();
            
            if (!allowed) {
                log.warn("Rate limit exceeded for endpoint: {}, client: {}, count: {}/{}, admin: {}", 
                    endpoint, clientKey, currentCount, config.maxRequests(), isAdmin);
            } else {
                log.debug("Rate limit check passed for endpoint: {}, client: {}, count: {}/{}", 
                    endpoint, clientKey, currentCount, config.maxRequests());
            }
            
            return allowed;
            
        } catch (Exception e) {
            log.error("Error checking rate limit for key: {}", redisKey, e);
            // Fail open - allow request if Redis fails
            return true;
        }
    }
    
    /**
     * Get the rate limit configuration for a specific endpoint
     * Supports different limits per endpoint type with configurable values
     */
    private RateLimitConfig getConfigForEndpoint(String endpoint) {
        // Build endpoint limits map dynamically from configuration properties
        Map<String, RateLimitConfig> endpointLimits = getEndpointLimitsMap();
        
        // Check for exact match first
        if (endpointLimits.containsKey(endpoint)) {
            return endpointLimits.get(endpoint);
        }
        
        // Check for pattern matches (e.g., /api/auth/* matches /api/auth/login)
        for (Map.Entry<String, RateLimitConfig> entry : endpointLimits.entrySet()) {
            String pattern = entry.getKey();
            if (!DEFAULT_ENDPOINT.equals(pattern) && endpoint.startsWith(pattern)) {
                return entry.getValue();
            }
        }
        
        // Return default configuration
        return endpointLimits.get(DEFAULT_ENDPOINT);
    }
    
    /**
     * Build the endpoint limits map from configuration properties
     * This allows for runtime configuration of rate limits
     */
    private Map<String, RateLimitConfig> getEndpointLimitsMap() {
        Map<String, RateLimitConfig> limits = new HashMap<>();
        limits.put("/api/auth/login", new RateLimitConfig(authMaxRequests, authWindowSeconds));
        limits.put("/api/auth/register", new RateLimitConfig(registerMaxRequests, registerWindowSeconds));
        limits.put("/api/documents/upload", new RateLimitConfig(uploadMaxRequests, uploadWindowSeconds));
        limits.put(DEFAULT_ENDPOINT, new RateLimitConfig(defaultMaxRequests, defaultWindowSeconds));
        return limits;
    }
    
    /**
     * Build Redis key for rate limiting
     * Format: rate_limit:{endpoint}:{clientKey}
     */
    private String buildRedisKey(String endpoint, String clientKey) {
        return RATE_LIMIT_PREFIX + endpoint + ":" + clientKey;
    }
    
    /**
     * Get the current request count for a client on a specific endpoint
     * Useful for monitoring and debugging
     */
    public long getCurrentCount(String clientKey, String endpoint) {
        String redisKey = buildRedisKey(endpoint, clientKey);
        try {
            String count = redisTemplate.opsForValue().get(redisKey);
            return count != null ? Long.parseLong(count) : 0;
        } catch (Exception e) {
            log.error("Error getting current count for key: {}", redisKey, e);
            return 0;
        }
    }
    
    /**
     * Get the remaining time until rate limit reset
     * Returns -1 if no limit is active or on error
     */
    public long getTimeUntilReset(String clientKey, String endpoint) {
        String redisKey = buildRedisKey(endpoint, clientKey);
        try {
            Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
            return ttl != null ? ttl : -1;
        } catch (Exception e) {
            log.error("Error getting TTL for key: {}", redisKey, e);
            return -1;
        }
    }
    
    /**
     * Manually reset rate limit for a specific client and endpoint
     * Useful for admin operations or testing
     */
    public void resetRateLimit(String clientKey, String endpoint) {
        String redisKey = buildRedisKey(endpoint, clientKey);
        try {
            redisTemplate.delete(redisKey);
            log.info("Rate limit reset for endpoint: {}, client: {}", endpoint, clientKey);
        } catch (Exception e) {
            log.error("Error resetting rate limit for key: {}", redisKey, e);
        }
    }
    
    /**
     * Check if the current user is an admin
     */
    private boolean isAdminUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        
        return auth.getAuthorities().stream()
            .anyMatch(grantedAuthority -> 
                "ROLE_ADMIN".equals(grantedAuthority.getAuthority()));
    }
    
    /**
     * Configuration record for rate limits
     */
    private record RateLimitConfig(int maxRequests, int windowSeconds) {}
    
    // Legacy methods for backward compatibility
    
    public boolean allowRequest(String identifier) {
        return allowRequest(identifier, DEFAULT_ENDPOINT);
    }
    
    public boolean isLocked(String identifier) {
        String redisKey = RATE_LIMIT_PREFIX + DEFAULT_ENDPOINT + ":" + identifier;
        try {
            String count = redisTemplate.opsForValue().get(redisKey);
            return count != null && Integer.parseInt(count) >= MAX_FAILED_ATTEMPTS;
        } catch (Exception e) {
            log.error("Error checking lock status for: {}", identifier, e);
            return false;
        }
    }
    
    public void recordFailedAttempt(String identifier) {
        String redisKey = FAILED_ATTEMPTS_PREFIX + identifier;
        try {
            Long attempts = redisTemplate.opsForValue().increment(redisKey);
            if (attempts != null && attempts == 1) {
                redisTemplate.expire(redisKey, 15, TimeUnit.MINUTES);
            }
            
            if (attempts != null && attempts >= MAX_FAILED_ATTEMPTS) {
                log.warn("Compte verrouillé après {} tentatives: {}", attempts, identifier);
            }
        } catch (Exception e) {
            log.error("Error recording failed attempt for: {}", identifier, e);
        }
    }
    
    public void resetAttempts(String identifier) {
        String redisKey = FAILED_ATTEMPTS_PREFIX + identifier;
        try {
            redisTemplate.delete(redisKey);
            log.info("Compteur de tentatives réinitialisé pour: {}", identifier);
        } catch (Exception e) {
            log.error("Error resetting attempts for: {}", identifier, e);
        }
    }
    
    public int getRemainingAttempts(String identifier) {
        String redisKey = FAILED_ATTEMPTS_PREFIX + identifier;
        try {
            String count = redisTemplate.opsForValue().get(redisKey);
            int attempts = count != null ? Integer.parseInt(count) : 0;
            return Math.max(0, MAX_FAILED_ATTEMPTS - attempts);
        } catch (Exception e) {
            log.error("Error getting remaining attempts for: {}", identifier, e);
            return MAX_FAILED_ATTEMPTS;
        }
    }
}
