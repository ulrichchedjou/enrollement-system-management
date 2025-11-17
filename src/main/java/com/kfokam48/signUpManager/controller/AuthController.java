package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.dto.*;
import com.kfokam48.signUpManager.entity.*;
import com.kfokam48.signUpManager.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final InscriptionService inscriptionService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final TwoFactorService twoFactorService;
    private final SessionService sessionService;
    private final RateLimitService rateLimitService;
    private final PasswordPolicyService passwordPolicyService;
    private final AuditService auditService;
    
    @GetMapping("/user")
    public Inscription getCurrentUser(@AuthenticationPrincipal OAuth2User oauth2User) {
        return inscriptionService.creerDepuisOAuth2(oauth2User);
    }
    
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        // Rate limiting
        if (!rateLimitService.allowRequest(request.getEmail())) {
            return ResponseEntity.status(429).body(Map.of("error", "Trop de tentatives. Veuillez réessayer plus tard."));
        }
        
        if (rateLimitService.isLocked(request.getEmail())) {
            return ResponseEntity.status(423).body(Map.of("error", "Compte verrouillé. Réessayez dans 15 minutes."));
        }
        
        // Vérifier les credentials
        User user = userService.findByEmail(request.getEmail())
            .orElse(null);
        
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            rateLimitService.recordFailedAttempt(request.getEmail());
            auditService.logLoginAttempt(request.getEmail(), false);
            return ResponseEntity.status(401).body(Map.of(
                "error", "Identifiants invalides",
                "remainingAttempts", rateLimitService.getRemainingAttempts(request.getEmail())
            ));
        }
        
        // Vérifier 2FA si activé
        if (twoFactorService.is2FAEnabled(user.getId())) {
            if (request.getTwoFactorCode() == null) {
                return ResponseEntity.ok(Map.of("requires2FA", true));
            }
            
            boolean valid = twoFactorService.validateCode(user.getId(), request.getTwoFactorCode()) ||
                           twoFactorService.validateBackupCode(user.getId(), request.getTwoFactorCode());
            
            if (!valid) {
                return ResponseEntity.status(401).body(Map.of("error", "Code 2FA invalide"));
            }
        }
        
        // Succès
        rateLimitService.resetAttempts(request.getEmail());
        auditService.logLoginAttempt(request.getEmail(), true);
        
        // Créer session
        UserSession session = sessionService.createSession(user.getId(), httpRequest);
        
        // Générer tokens
        String accessToken = jwtService.generateToken(user.getEmail(), user.getId());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());
        
        return ResponseEntity.ok(new AuthResponse(accessToken, refreshToken.getToken(), 3600L));
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> request) {
        String refreshTokenStr = request.get("refreshToken");
        
        try {
            RefreshToken refreshToken = refreshTokenService.validateRefreshToken(refreshTokenStr);
            User user = userService.findByEmail(jwtService.extractEmail(refreshTokenStr))
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            
            String newAccessToken = jwtService.generateToken(user.getEmail(), user.getId());
            
            return ResponseEntity.ok(Map.of(
                "accessToken", newAccessToken,
                "tokenType", "Bearer",
                "expiresIn", 3600
            ));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("Authorization") String token, HttpServletRequest request) {
        String email = jwtService.extractEmail(token.replace("Bearer ", ""));
        User user = userService.findByEmail(email).orElseThrow();
        
        // Révoquer tous les tokens
        refreshTokenService.revokeAllUserTokens(user.getId());
        
        return ResponseEntity.ok(Map.of("message", "Déconnexion réussie"));
    }
    
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        // Vérifier ancien mot de passe
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            return ResponseEntity.status(400).body(Map.of("error", "Ancien mot de passe incorrect"));
        }
        
        // Vérifier confirmation
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.status(400).body(Map.of("error", "Les mots de passe ne correspondent pas"));
        }
        
        // Valider politique
        PasswordPolicyService.ValidationResult validation = passwordPolicyService.validatePassword(request.getNewPassword());
        if (!validation.isValid()) {
            return ResponseEntity.status(400).body(Map.of("errors", validation.getErrors()));
        }
        
        // Vérifier réutilisation
        if (passwordPolicyService.isPasswordReused(user.getId(), request.getNewPassword())) {
            return ResponseEntity.status(400).body(Map.of("error", "Ce mot de passe a déjà été utilisé récemment"));
        }
        
        // Changer le mot de passe
        String newPasswordHash = passwordEncoder.encode(request.getNewPassword());
        user.setPassword(newPasswordHash);
        userService.save(user);
        
        // Sauvegarder dans l'historique
        passwordPolicyService.savePasswordHistory(user.getId(), newPasswordHash);
        
        // Révoquer toutes les sessions sauf la courante
        refreshTokenService.revokeAllUserTokens(user.getId());
        
        return ResponseEntity.ok(Map.of("message", "Mot de passe changé avec succès"));
    }
    
    @GetMapping("/sessions")
    public ResponseEntity<List<UserSession>> getSessions() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        return ResponseEntity.ok(sessionService.getActiveSessions(user.getId()));
    }
    
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<?> revokeSession(@PathVariable String sessionId) {
        sessionService.revokeSession(sessionId);
        return ResponseEntity.ok(Map.of("message", "Session révoquée"));
    }
    
    @DeleteMapping("/sessions")
    public ResponseEntity<?> revokeAllSessions() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        sessionService.revokeAllSessions(user.getId());
        return ResponseEntity.ok(Map.of("message", "Toutes les sessions révoquées"));
    }
}