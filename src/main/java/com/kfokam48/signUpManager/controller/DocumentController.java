package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.entity.Document;
import com.kfokam48.signUpManager.entity.DocumentAnnotation;
import com.kfokam48.signUpManager.repository.DocumentAnnotationRepository;
import com.kfokam48.signUpManager.service.CloudStorageService;
import com.kfokam48.signUpManager.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {
    
    private final DocumentService documentService;
    private final CloudStorageService cloudStorageService;
    private final DocumentAnnotationRepository annotationRepository;
    
    @PostMapping("/upload")
    public CompletableFuture<ResponseEntity<?>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("inscriptionId") Long inscriptionId,
            @RequestParam("docType") String docType) {
        
        return documentService.validateAndStore(file, inscriptionId, docType)
            .thenApply(result -> {
                if (result.valid()) {
                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", result.message(),
                        "url", result.path()
                    ));
                } else {
                    return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "error", result.message()
                    ));
                }
            });
    }
    
    @GetMapping("/inscription/{inscriptionId}")
    public ResponseEntity<List<Document>> getDocumentsByInscription(@PathVariable Long inscriptionId) {
        return ResponseEntity.ok(documentService.getDocumentsByInscription(inscriptionId));
    }
    
    @GetMapping("/{documentId}")
    public ResponseEntity<?> getDocument(@PathVariable Long documentId) {
        return documentService.getDocument(documentId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/{documentId}/preview")
    public ResponseEntity<?> getDocumentPreview(@PathVariable Long documentId) {
        return documentService.getDocument(documentId)
            .map(doc -> {
                String previewUrl = cloudStorageService.generatePresignedUrl(
                    doc.getStorageUrl(), Duration.ofHours(1));
                return ResponseEntity.ok(Map.of("previewUrl", previewUrl));
            })
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<List<Document>> getPendingDocuments() {
        return ResponseEntity.ok(documentService.getPendingDocuments());
    }
    
    @GetMapping("/fraudulent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Document>> getFraudulentDocuments() {
        return ResponseEntity.ok(documentService.getFraudulentDocuments());
    }
    
    @PostMapping("/{documentId}/annotate")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<?> addAnnotation(
            @PathVariable Long documentId,
            @RequestBody DocumentAnnotation annotation) {
        
        annotation.setDocumentId(documentId);
        DocumentAnnotation saved = annotationRepository.save(annotation);
        
        return ResponseEntity.ok(Map.of(
            "success", true,
            "annotationId", saved.getId()
        ));
    }
    
    @GetMapping("/{documentId}/annotations")
    public ResponseEntity<List<DocumentAnnotation>> getAnnotations(@PathVariable Long documentId) {
        return ResponseEntity.ok(annotationRepository.findByDocumentId(documentId));
    }
    
    @PutMapping("/{documentId}/validate")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<?> validateDocument(
            @PathVariable Long documentId,
            @RequestParam String agentId,
            @RequestParam boolean approved,
            @RequestParam(required = false) String message) {
        
        return documentService.getDocument(documentId)
            .map(doc -> {
                doc.setValidated(approved);
                doc.setValidatedBy(agentId);
                doc.setValidationMessage(message);
                doc.setStatus(approved ? Document.DocumentStatus.VALIDATED : Document.DocumentStatus.REJECTED);
                documentService.getDocument(documentId); // Save via repository
                
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", approved ? "Document validé" : "Document rejeté"
                ));
            })
            .orElse(ResponseEntity.notFound().build());
    }
}
