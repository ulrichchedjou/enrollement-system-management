package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.dto.InscriptionRequest;
import com.kfokam48.signUpManager.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Mono;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {
    
    private final AnalyticsService analyticsService;
    private final IntegrationService integrationService;
    private final DocumentService documentService;
    private final AgentService agentService;
    private final InscriptionService inscriptionService;
    
    @GetMapping("/stats/realtime")
    public ResponseEntity<Map<String, Object>> getRealtimeStats() {
        return ResponseEntity.ok(analyticsService.getRealtimeStats());
    }
    
    @GetMapping("/stats/heatmap")
    public ResponseEntity<Map<String, Object>> getHeatmapData() {
        return ResponseEntity.ok(analyticsService.getHeatmapData());
    }
    
    @GetMapping("/stats/completion")
    public ResponseEntity<Map<String, Object>> getCompletionRates() {
        return ResponseEntity.ok(Map.of("rates", analyticsService.getCompletionRateByStep()));
    }
    
    @GetMapping("/etablissements/autocomplete")
    public Mono<ResponseEntity<Object>> autocompleteEtablissement(@RequestParam String q) {
        return integrationService.autocompleteEtablissement(q)
            .map(ResponseEntity::ok);
    }
    
    @GetMapping("/address/geocode")
    public Mono<ResponseEntity<Object>> geocodeAddress(@RequestParam String address) {
        return integrationService.geolocateAddress(address)
            .map(ResponseEntity::ok);
    }
    
    @PostMapping("/documents/upload")
    public ResponseEntity<Object> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("inscriptionId") Long inscriptionId,
            @RequestParam("docType") String docType) {
        try {
            var resultFuture = documentService.validateAndStore(file, inscriptionId, docType);
            var result = resultFuture.get(); // Wait for async result
            return ResponseEntity.ok(Map.of(
                "success", result.valid(),
                "message", result.message(),
                "path", result.path()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/agents/{agent}/dossiers")
    public ResponseEntity<Object> getDossiersByAgent(@PathVariable String agent) {
        return ResponseEntity.ok(agentService.getDossiersByAgent(agent));
    }
    
    @GetMapping("/dossiers/priority")
    public ResponseEntity<Object> getDossiersByPriority() {
        return ResponseEntity.ok(agentService.getDossiersByPriority());
    }
    
    @PostMapping("/inscriptions/manual")
    public ResponseEntity<Object> createManualInscription(@RequestBody InscriptionRequest request) {
        try {
            var inscription = inscriptionService.creerInscriptionManuelle(request);
            return ResponseEntity.ok(Map.of("success", true, "inscriptionId", inscription.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}