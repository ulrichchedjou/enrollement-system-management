package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Document;
import com.kfokam48.signUpManager.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.Tesseract;
import org.imgscalr.Scalr;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentService {
    
    private final DocumentRepository documentRepository;
    private final CloudStorageService cloudStorageService;
    private final AntivirusService antivirusService;
    
    @Value("${app.upload.path:uploads}")
    private String uploadBasePath;
    
    private final Set<String> allowedTypes = Set.of("pdf", "jpg", "jpeg", "png");
    private final Tesseract tesseract = initTesseract();
    
    private Tesseract initTesseract() {
        Tesseract t = new Tesseract();
        t.setDatapath("tessdata");
        t.setLanguage("fra+eng");
        return t;
    }
    
    public CompletableFuture<DocumentValidationResult> validateAndStore(MultipartFile file, Long inscriptionId, String docType) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Validation format et taille
                if (!isValidFormat(file)) return new DocumentValidationResult(false, "Format non autorisé", null);
                if (!isValidSize(file, docType)) return new DocumentValidationResult(false, "Taille dépassée", null);
                
                // Calcul du hash
                String hash = calculateHash(file.getBytes());
                
                // Vérifier duplication
                Optional<Document> duplicate = documentRepository.findByHash(hash);
                if (duplicate.isPresent()) {
                    log.warn("Document dupliqué détecté pour inscription {}", inscriptionId);
                    return new DocumentValidationResult(false, "Document déjà utilisé", null);
                }
                
                // Créer l'entité Document
                Document document = new Document();
                document.setInscriptionId(inscriptionId);
                document.setOriginalFilename(file.getOriginalFilename());
                document.setContentType(file.getContentType());
                document.setFileSize(file.getSize());
                document.setDocumentType(docType);
                document.setHash(hash);
                document.setStatus(Document.DocumentStatus.VALIDATING);
                
                // Stockage local temporaire
                String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
                Path localPath = Paths.get(uploadBasePath, inscriptionId.toString(), filename);
                Files.createDirectories(localPath.getParent());
                Files.copy(file.getInputStream(), localPath, StandardCopyOption.REPLACE_EXISTING);
                document.setLocalPath(localPath.toString());
                document.setFilename(filename);
                
                // Compression si image
                if (isImage(file.getContentType())) {
                    compressImage(localPath);
                }
                
                // Antivirus scan before cloud storage upload
                AntivirusService.ScanResult scanResult = antivirusService.scanFile(
                    localPath, inscriptionId, null, "user_" + inscriptionId);
                
                if (!scanResult.isClean()) {
                    // Virus detected or scan failed - reject file
                    String errorMessage = scanResult.status().equals("INFECTED") 
                        ? "Virus détecté: " + scanResult.virusSignature()
                        : "Échec de l'analyse antivirus";
                    log.error("File rejected due to antivirus scan: {}", errorMessage);
                    return new DocumentValidationResult(false, errorMessage, null);
                }
                
                // Upload vers cloud storage (only if clean)
                String cloudUrl = cloudStorageService.uploadDocument(localPath.toFile(), inscriptionId, docType);
                document.setStorageUrl(cloudUrl);
                
                // Analyse spécialisée
                FraudAnalysis fraudAnalysis = performSpecializedAnalysis(localPath, docType);
                document.setFraudDetected(fraudAnalysis.isFraudulent());
                document.setFraudReason(fraudAnalysis.getReason());
                
                // OCR si applicable
                if (docType.equals("RELEVE_NOTES") || docType.equals("DIPLOME")) {
                    String ocrText = performOCR(localPath);
                    document.setOcrText(ocrText);
                }
                
                // Sauvegarder
                document.setStatus(fraudAnalysis.isFraudulent() ? 
                    Document.DocumentStatus.FRAUD_DETECTED : Document.DocumentStatus.VALIDATED);
                document.setValidated(!fraudAnalysis.isFraudulent());
                document.setValidationMessage(fraudAnalysis.getMessage());
                
                documentRepository.save(document);
                
                log.info("Document {} stocké et analysé: {}", docType, document.getId());
                return new DocumentValidationResult(true, "Document validé", cloudUrl);
                
            } catch (Exception e) {
                log.error("Erreur lors du traitement du document", e);
                return new DocumentValidationResult(false, "Erreur: " + e.getMessage(), null);
            }
        });
    }
    
    private boolean isValidFormat(MultipartFile file) {
        String ext = getFileExtension(file.getOriginalFilename()).toLowerCase();
        return allowedTypes.contains(ext);
    }
    
    private boolean isValidSize(MultipartFile file, String docType) {
        long maxSize = "diplome".equals(docType) ? 5 * 1024 * 1024 : 2 * 1024 * 1024; // 5Mo pour diplômes
        return file.getSize() <= maxSize;
    }
    
    private FraudAnalysis performSpecializedAnalysis(Path filePath, String docType) {
        return switch (docType) {
            case "RELEVE_NOTES", "DIPLOME" -> analyzeAcademicDocument(filePath);
            case "CNI" -> analyzeCNI(filePath);
            case "ACTE_NAISSANCE" -> analyzeBirthCertificate(filePath);
            case "PHOTO" -> analyzePhoto(filePath);
            default -> new FraudAnalysis(false, "Analyse non requise", "OK");
        };
    }
    
    private String performOCR(Path filePath) {
        try {
            File file = filePath.toFile();
            String result = tesseract.doOCR(file);
            log.info("OCR effectué sur: {}, {} caractères extraits", filePath, result.length());
            return result;
        } catch (Exception e) {
            log.error("Erreur OCR", e);
            return "";
        }
    }
    
    private FraudAnalysis analyzeAcademicDocument(Path filePath) {
        try {
            String text = performOCR(filePath);
            
            // Vérifier présence d'informations essentielles
            boolean hasGrades = text.matches(".*\\d+[,.]\\d+.*");
            boolean hasInstitution = text.length() > 100;
            
            if (!hasGrades || !hasInstitution) {
                return new FraudAnalysis(true, "Document incomplet ou illisible", "INCOMPLETE");
            }
            
            // Vérifier métadonnées suspectes
            if (hasSuspiciousMetadata(filePath)) {
                return new FraudAnalysis(true, "Métadonnées suspectes détectées", "METADATA_FRAUD");
            }
            
            return new FraudAnalysis(false, "Document valide", "OK");
        } catch (Exception e) {
            return new FraudAnalysis(false, "Analyse partielle", "PARTIAL");
        }
    }
    
    private FraudAnalysis analyzeCNI(Path filePath) {
        try {
            BufferedImage image = ImageIO.read(filePath.toFile());
            
            // Vérifier dimensions minimales
            if (image.getWidth() < 800 || image.getHeight() < 500) {
                return new FraudAnalysis(true, "Résolution insuffisante", "LOW_QUALITY");
            }
            
            // Vérifier métadonnées
            if (hasSuspiciousMetadata(filePath)) {
                return new FraudAnalysis(true, "Document potentiellement modifié", "MODIFIED");
            }
            
            return new FraudAnalysis(false, "CNI valide", "OK");
        } catch (Exception e) {
            return new FraudAnalysis(true, "Erreur d'analyse", "ERROR");
        }
    }
    
    private FraudAnalysis analyzeBirthCertificate(Path filePath) {
        try {
            String text = performOCR(filePath);
            
            // Rechercher mots-clés officiels
            boolean hasOfficialMarks = text.toLowerCase().contains("république") || 
                                      text.toLowerCase().contains("mairie") ||
                                      text.toLowerCase().contains("officier");
            
            if (!hasOfficialMarks) {
                return new FraudAnalysis(true, "Absence de mentions officielles", "UNOFFICIAL");
            }
            
            return new FraudAnalysis(false, "Acte valide", "OK");
        } catch (Exception e) {
            return new FraudAnalysis(false, "Analyse partielle", "PARTIAL");
        }
    }
    
    private FraudAnalysis analyzePhoto(Path filePath) {
        try {
            BufferedImage image = ImageIO.read(filePath.toFile());
            
            // Vérifier ratio approximatif 3.5x4.5
            double ratio = (double) image.getWidth() / image.getHeight();
            double expectedRatio = 3.5 / 4.5;
            
            if (Math.abs(ratio - expectedRatio) > 0.2) {
                return new FraudAnalysis(true, "Ratio de photo incorrect", "WRONG_RATIO");
            }
            
            return new FraudAnalysis(false, "Photo valide", "OK");
        } catch (Exception e) {
            return new FraudAnalysis(true, "Erreur d'analyse", "ERROR");
        }
    }
    
    private boolean hasSuspiciousMetadata(Path filePath) {
        // Vérification basique des métadonnées
        try {
            File file = filePath.toFile();
            long lastModified = file.lastModified();
            long now = System.currentTimeMillis();
            
            // Fichier modifié dans les dernières 24h (suspect pour documents officiels)
            return (now - lastModified) < 86400000;
        } catch (Exception e) {
            return false;
        }
    }
    
    private void compressImage(Path imagePath) throws IOException {
        BufferedImage image = ImageIO.read(imagePath.toFile());
        
        // Redimensionner si trop grand
        if (image.getWidth() > 2000) {
            BufferedImage resized = Scalr.resize(image, Scalr.Method.QUALITY, 
                Scalr.Mode.FIT_TO_WIDTH, 2000, Scalr.OP_ANTIALIAS);
            ImageIO.write(resized, "jpg", imagePath.toFile());
            log.info("Image compressée: {}", imagePath);
        }
    }
    
    private boolean isImage(String contentType) {
        return contentType != null && contentType.startsWith("image/");
    }
    
    private String calculateHash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return Integer.toHexString(Arrays.hashCode(data));
        }
    }
    
    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
    
    public List<Document> getDocumentsByInscription(Long inscriptionId) {
        return documentRepository.findByInscriptionId(inscriptionId);
    }
    
    public Optional<Document> getDocument(Long documentId) {
        return documentRepository.findById(documentId);
    }
    
    public List<Document> getPendingDocuments() {
        return documentRepository.findPendingDocuments();
    }
    
    public List<Document> getFraudulentDocuments() {
        return documentRepository.findByFraudDetectedTrue();
    }
    
    public record DocumentValidationResult(boolean valid, String message, String path) {}
    
    public static class FraudAnalysis {
        private final boolean fraudulent;
        private final String reason;
        private final String message;
        
        public FraudAnalysis(boolean fraudulent, String reason, String message) {
            this.fraudulent = fraudulent;
            this.reason = reason;
            this.message = message;
        }
        
        public boolean isFraudulent() { return fraudulent; }
        public String getReason() { return reason; }
        public String getMessage() { return message; }
    }
}