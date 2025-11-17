package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.RefreshToken;
import com.kfokam48.signUpManager.repository.RefreshTokenRepository;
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
public class RefreshTokenService {
    
    private final RefreshTokenRepository refreshTokenRepository;
    private static final int REFRESH_TOKEN_VALIDITY_DAYS = 30;
    
    @Transactional
    public RefreshToken createRefreshToken(Long userId) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setUserId(userId);
        refreshToken.setExpiryDate(LocalDateTime.now().plusDays(REFRESH_TOKEN_VALIDITY_DAYS));
        
        refreshTokenRepository.save(refreshToken);
        
        log.info("Refresh token créé pour l'utilisateur {}", userId);
        return refreshToken;
    }
    
    public RefreshToken validateRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenAndRevokedFalse(token)
            .orElseThrow(() -> new RuntimeException("Refresh token invalide"));
        
        if (refreshToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Refresh token expiré");
        }
        
        return refreshToken;
    }
    
    @Transactional
    public void revokeToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findById(token)
            .orElseThrow(() -> new RuntimeException("Token non trouvé"));
        
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
        
        log.info("Refresh token révoqué: {}", token);
    }
    
    @Transactional
    public void revokeAllUserTokens(Long userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByUserIdAndRevokedFalse(userId);
        
        tokens.forEach(token -> token.setRevoked(true));
        refreshTokenRepository.saveAll(tokens);
        
        log.info("Tous les refresh tokens révoqués pour l'utilisateur {}", userId);
    }
    
    @Scheduled(cron = "0 0 2 * * *") // 2h du matin
    @Transactional
    public void cleanupExpiredTokens() {
        refreshTokenRepository.deleteByExpiryDateBefore(LocalDateTime.now());
        log.info("Nettoyage des refresh tokens expirés effectué");
    }
    
    public List<RefreshToken> getUserTokens(Long userId) {
        return refreshTokenRepository.findByUserId(userId);
    }
}
