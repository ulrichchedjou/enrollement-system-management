package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.service.AgentService;
import com.kfokam48.signUpManager.service.WorkflowService;
import com.kfokam48.signUpManager.entity.StatutInscription;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
public class AgentController {
    
    private final AgentService agentService;
    private final WorkflowService workflowService;
    
    @GetMapping("/{username}/dashboard")
    public ResponseEntity<Object> getAgentDashboard(@PathVariable String username) {
        return ResponseEntity.ok(agentService.getAgentDashboard(username));
    }
    
    @PostMapping("/dossier/{inscriptionId}/validate")
    public ResponseEntity<Object> validateDossier(@PathVariable Long inscriptionId) {
        workflowService.processWorkflow(inscriptionId, StatutInscription.VALIDEE);
        return ResponseEntity.ok(Map.of("success", true, "message", "Dossier validé"));
    }
    
    @PostMapping("/dossier/{inscriptionId}/reject")
    public ResponseEntity<Object> rejectDossier(
            @PathVariable Long inscriptionId,
            @RequestBody Map<String, String> motifs) {
        workflowService.processWorkflow(inscriptionId, StatutInscription.REJETEE);
        return ResponseEntity.ok(Map.of("success", true, "message", "Dossier rejeté", "motifs", motifs));
    }
}