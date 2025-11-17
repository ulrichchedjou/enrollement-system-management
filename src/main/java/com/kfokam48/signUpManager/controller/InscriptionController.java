package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.entity.*;
import com.kfokam48.signUpManager.repository.*;
import com.kfokam48.signUpManager.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inscriptions")
@RequiredArgsConstructor
public class InscriptionController {
    
    private final InscriptionRepository inscriptionRepository;
    private final InscriptionDraftRepository draftRepository;
    private final InscriptionSearchService searchService;
    private final InscriptionExportService exportService;
    private final InscriptionHistoryService historyService;
    
    @PostMapping
    public ResponseEntity<Inscription> creer(@RequestBody Inscription inscription) {
        if (inscriptionRepository.existsByEmail(inscription.getEmail())) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(inscriptionRepository.save(inscription));
    }
    
    @GetMapping
    public Page<Inscription> lister(Pageable pageable) {
        return inscriptionRepository.findAll(pageable);
    }
    
    @GetMapping("/search")
    public Page<Inscription> search(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) StatutInscription statut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestParam(required = false) String formation,
            @RequestParam(required = false) Integer prioriteMin,
            @RequestParam(required = false) String agentAssigne,
            Pageable pageable) {
        
        return searchService.search(nom, email, statut, dateDebut, dateFin, 
                                   formation, prioriteMin, agentAssigne, pageable);
    }
    
    @PutMapping("/{id}/statut")
    public ResponseEntity<Inscription> modifierStatut(@PathVariable Long id, @RequestParam StatutInscription statut) {
        return inscriptionRepository.findById(id)
                .map(inscription -> {
                    inscription.setStatut(statut);
                    return ResponseEntity.ok(inscriptionRepository.save(inscription));
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        if (inscriptionRepository.existsById(id)) {
            inscriptionRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/{id}/history")
    public ResponseEntity<List<InscriptionHistory>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(historyService.getHistory(id));
    }
    
    @PostMapping("/draft")
    public ResponseEntity<InscriptionDraft> saveDraft(@RequestBody InscriptionDraft draft) {
        draft.setLastModified(java.time.LocalDateTime.now());
        
        // Calculer pourcentage de complétion
        int completion = 0;
        if (draft.getNom() != null && !draft.getNom().isEmpty()) completion += 15;
        if (draft.getPrenom() != null && !draft.getPrenom().isEmpty()) completion += 15;
        if (draft.getEmail() != null && !draft.getEmail().isEmpty()) completion += 15;
        if (draft.getTelephone() != null && !draft.getTelephone().isEmpty()) completion += 10;
        if (draft.getDateNaissance() != null && !draft.getDateNaissance().isEmpty()) completion += 15;
        if (draft.getAdresse() != null && !draft.getAdresse().isEmpty()) completion += 10;
        if (draft.getFormationDemandee() != null && !draft.getFormationDemandee().isEmpty()) completion += 20;
        
        draft.setCompletionPercentage(completion);
        
        return ResponseEntity.ok(draftRepository.save(draft));
    }
    
    @GetMapping("/drafts")
    public ResponseEntity<List<InscriptionDraft>> getDrafts(@RequestParam String userId) {
        return ResponseEntity.ok(draftRepository.findByUserId(userId));
    }
    
    @PostMapping("/draft/{id}/submit")
    public ResponseEntity<?> submitDraft(@PathVariable Long id) {
        return draftRepository.findById(id)
            .map(draft -> {
                Inscription inscription = new Inscription();
                inscription.setNom(draft.getNom());
                inscription.setPrenom(draft.getPrenom());
                inscription.setEmail(draft.getEmail());
                inscription.setTelephone(draft.getTelephone());
                inscription.setDateNaissance(draft.getDateNaissance());
                inscription.setAdresse(draft.getAdresse());
                inscription.setFormationDemandee(draft.getFormationDemandee());
                
                Inscription saved = inscriptionRepository.save(inscription);
                draftRepository.deleteById(id);
                
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "inscriptionId", saved.getId()
                ));
            })
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/export/excel")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(required = false) List<Long> ids) {
        byte[] excel = exportService.exportToExcel(ids);
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inscriptions.xlsx")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(excel);
    }
    
    @GetMapping("/export/csv")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<String> exportCSV(@RequestParam(required = false) List<Long> ids) {
        String csv = exportService.exportToCSV(ids);
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inscriptions.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }
}