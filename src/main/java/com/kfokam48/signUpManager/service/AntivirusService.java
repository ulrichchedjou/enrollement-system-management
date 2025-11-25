package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.AntivirusScanLog;
import com.kfokam48.signUpManager.repository.AntivirusScanLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class AntivirusService {
    
    @Value("${app.antivirus.enabled:true}")
    private boolean antivirusEnabled;
    
    @Value("${app.antivirus.clamav.host:localhost}")
    private String clamavHost;
    
    @Value("${app.antivirus.clamav.port:3310}")
    private int clamavPort;
    
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final AntivirusScanLogRepository scanLogRepository;
    
    public ScanResult scanFile(Path filePath, Long inscriptionId, Long documentId, String userId) {
        if (!antivirusEnabled) {
            log.warn("Antivirus scanning is disabled");
            logScanResult(filePath, inscriptionId, documentId, userId, 
                new ScanResult(true, "DISABLED", null));
            return new ScanResult(true, "DISABLED", null);
        }
        
        try {
            ClamAVClient clamAV = new ClamAVClient(clamavHost, clamavPort);
            byte[] fileBytes = Files.readAllBytes(filePath);
            
            ScanResult result = clamAV.scan(fileBytes);
            
            if (!result.isClean()) {
                handleVirusDetection(filePath, inscriptionId, documentId, userId, result);
            }
            
            logScanResult(filePath, inscriptionId, documentId, userId, result);
            return result;
            
        } catch (IOException e) {
            log.error("Antivirus scan failed for file: {}", filePath, e);
            // Fail-safe: reject file if scan fails
            ScanResult failResult = new ScanResult(false, "SCAN_FAILED", "Unable to scan file: " + e.getMessage());
            logScanResult(filePath, inscriptionId, documentId, userId, failResult);
            return failResult;
        }
    }
    
    private void handleVirusDetection(
        Path filePath, 
        Long inscriptionId,
        Long documentId,
        String userId, 
        ScanResult result
    ) {
        log.error("VIRUS DETECTED: file={}, inscription={}, document={}, user={}, signature={}", 
            filePath, inscriptionId, documentId, userId, result.virusSignature());
        
        // Delete infected file immediately
        try {
            Files.deleteIfExists(filePath);
            log.info("Infected file deleted: {}", filePath);
        } catch (IOException e) {
            log.error("Failed to delete infected file: {}", filePath, e);
        }
        
        // Audit log
        auditService.logSecurityIncident(
            "VIRUS_DETECTED",
            userId,
            Map.of(
                "inscriptionId", inscriptionId != null ? inscriptionId : "N/A",
                "documentId", documentId != null ? documentId : "N/A",
                "filename", filePath.getFileName().toString(),
                "signature", result.virusSignature()
            )
        );
        
        // Notify admins
        notificationService.sendToAdmin(
            String.format("ALERTE SÉCURITÉ: Virus détecté - User: %s, File: %s, Signature: %s",
                userId, filePath.getFileName(), result.virusSignature())
        );
    }
    
    private void logScanResult(Path filePath, Long inscriptionId, Long documentId, String userId, ScanResult result) {
        log.info("Antivirus scan completed: file={}, inscription={}, document={}, clean={}, signature={}", 
            filePath.getFileName(), inscriptionId, documentId, result.isClean(), result.virusSignature());
        
        // Store scan log in database
        AntivirusScanLog scanLog = new AntivirusScanLog();
        scanLog.setInscriptionId(inscriptionId);
        scanLog.setDocumentId(documentId);
        scanLog.setUserId(userId);
        scanLog.setFilename(filePath.getFileName().toString());
        scanLog.setScanTimestamp(LocalDateTime.now());
        scanLog.setClean(result.isClean());
        scanLog.setStatus(result.status());
        scanLog.setVirusSignature(result.virusSignature());
        scanLog.setAntivirusVersion("ClamAV"); // Could be enhanced to get actual version
        scanLog.setScanDetails(String.format("Scan completed at %s. Status: %s", 
            LocalDateTime.now(), result.status()));
        
        scanLogRepository.save(scanLog);
    }
    
    public record ScanResult(boolean isClean, String status, String virusSignature) {}
}
