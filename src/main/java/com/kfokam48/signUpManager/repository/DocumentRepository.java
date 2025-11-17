package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByInscriptionId(Long inscriptionId);
    Optional<Document> findByHash(String hash);
    List<Document> findByFraudDetectedTrue();
    
    @Query("SELECT d FROM Document d WHERE d.status = 'PENDING' ORDER BY d.uploadedAt ASC")
    List<Document> findPendingDocuments();
    
    List<Document> findByInscriptionIdAndDocumentType(Long inscriptionId, String documentType);
}
