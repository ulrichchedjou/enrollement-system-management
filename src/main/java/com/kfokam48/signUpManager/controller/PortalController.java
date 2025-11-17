package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.service.DossierTrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/portal")
@RequiredArgsConstructor
public class PortalController {
    
    private final DossierTrackingService trackingService;
    
    @GetMapping("/dossier")
    public ResponseEntity<Map<String, Object>> getDossierStatus(@RequestParam String token) {
        try {
            Map<String, Object> trackingInfo = trackingService.getTrackingInfo(token);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", trackingInfo
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
    
    @GetMapping("/dossier/timeline")
    public ResponseEntity<Object> getDossierTimeline(@RequestParam String token) {
        // Timeline détaillée des étapes
        return ResponseEntity.ok(Map.of(
            "timeline", new Object[]{
                Map.of("etape", "SOUMISE", "date", "2024-01-15 10:30", "statut", "completed"),
                Map.of("etape", "PRE_VALIDATION", "date", "2024-01-15 10:32", "statut", "completed"),
                Map.of("etape", "CONTROLE_MANUEL", "date", "2024-01-15 10:35", "statut", "current"),
                Map.of("etape", "VALIDEE", "date", null, "statut", "pending")
            }
        ));
    }
}