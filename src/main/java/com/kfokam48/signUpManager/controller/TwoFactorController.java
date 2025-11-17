package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.service.TwoFactorService;
import com.kfokam48.signUpManager.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/2fa")
@RequiredArgsConstructor
public class TwoFactorController {
    
    private final TwoFactorService twoFactorService;
    private final UserService userService;
    
    @PostMapping("/setup")
    public ResponseEntity<?> setup2FA() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        String secret = twoFactorService.generateSecret(user.getId());
        String qrCodeUrl = twoFactorService.getQRCodeUrl(user.getId(), email);
        
        return ResponseEntity.ok(Map.of(
            "secret", secret,
            "qrCodeUrl", qrCodeUrl,
            "message", "Scannez le QR code avec votre application d'authentification"
        ));
    }
    
    @PostMapping("/verify")
    public ResponseEntity<?> verify2FA(@RequestBody Map<String, String> request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        String code = request.get("code");
        
        if (twoFactorService.validateCode(user.getId(), code)) {
            twoFactorService.enable2FA(user.getId());
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "2FA activé avec succès"
            ));
        }
        
        return ResponseEntity.status(400).body(Map.of(
            "success", false,
            "error", "Code invalide"
        ));
    }
    
    @PostMapping("/disable")
    public ResponseEntity<?> disable2FA(@RequestBody Map<String, String> request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        String code = request.get("code");
        
        if (twoFactorService.validateCode(user.getId(), code)) {
            twoFactorService.disable2FA(user.getId());
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "2FA désactivé"
            ));
        }
        
        return ResponseEntity.status(400).body(Map.of(
            "success", false,
            "error", "Code invalide"
        ));
    }
    
    @PostMapping("/backup-codes")
    public ResponseEntity<?> generateBackupCodes(@RequestBody Map<String, String> request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        String code = request.get("code");
        
        if (twoFactorService.validateCode(user.getId(), code)) {
            List<String> backupCodes = twoFactorService.generateBackupCodes(user.getId());
            return ResponseEntity.ok(Map.of(
                "backupCodes", backupCodes,
                "message", "Conservez ces codes en lieu sûr"
            ));
        }
        
        return ResponseEntity.status(400).body(Map.of(
            "success", false,
            "error", "Code invalide"
        ));
    }
    
    @GetMapping("/status")
    public ResponseEntity<?> get2FAStatus() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.findByEmail(email).orElseThrow();
        
        boolean enabled = twoFactorService.is2FAEnabled(user.getId());
        
        return ResponseEntity.ok(Map.of(
            "enabled", enabled
        ));
    }
}
