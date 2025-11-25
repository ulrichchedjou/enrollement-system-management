package com.kfokam48.signUpManager.filter;

import com.kfokam48.signUpManager.service.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitingFilterTest {
    
    @Mock
    private RateLimitService rateLimitService;
    
    @Mock
    private HttpServletRequest request;
    
    @Mock
    private HttpServletResponse response;
    
    @Mock
    private FilterChain filterChain;
    
    @Mock
    private SecurityContext securityContext;
    
    @Mock
    private Authentication authentication;
    
    private RateLimitingFilter filter;
    
    @BeforeEach
    void setUp() {
        filter = new RateLimitingFilter(rateLimitService);
        SecurityContextHolder.setContext(securityContext);
    }
    
    @Test
    void shouldAllowRequestWhenRateLimitNotExceeded() throws Exception {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(true);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(anyInt());
    }
    
    @Test
    void shouldBlockRequestWhenRateLimitExceeded() throws Exception {
        // Given
        StringWriter stringWriter = new StringWriter();
        PrintWriter writer = new PrintWriter(stringWriter);
        
        when(request.getRequestURI()).thenReturn("/api/auth/login");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(false);
        when(response.getWriter()).thenReturn(writer);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(response).setStatus(429);
        verify(response).setHeader("Retry-After", "60");
        verify(response).setContentType("application/json");
        verify(filterChain, never()).doFilter(request, response);
        
        String responseBody = stringWriter.toString();
        assertThat(responseBody).contains("Too many requests");
    }
    
    @Test
    void shouldExtractClientKeyWithIPOnly() throws Exception {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(true);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(rateLimitService).allowRequest("192.168.1.1", "/api/test");
    }
    
    @Test
    void shouldExtractClientKeyWithIPAndUserId() throws Exception {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn("user@example.com");
        when(authentication.getName()).thenReturn("user@example.com");
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(true);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(rateLimitService).allowRequest("192.168.1.1:user@example.com", "/api/test");
    }
    
    @Test
    void shouldExtractIPFromXForwardedForHeader() throws Exception {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getHeader("X-Forwarded-For")).thenReturn("10.0.0.1, 192.168.1.1");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(true);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(rateLimitService).allowRequest("10.0.0.1", "/api/test");
    }
    
    @Test
    void shouldExtractIPFromXRealIPHeader() throws Exception {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("10.0.0.2");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(rateLimitService.allowRequest(anyString(), anyString())).thenReturn(true);
        
        // When
        filter.doFilterInternal(request, response, filterChain);
        
        // Then
        verify(rateLimitService).allowRequest("10.0.0.2", "/api/test");
    }
}
