package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.DocumentAnnotation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentAnnotationRepository extends JpaRepository<DocumentAnnotation, Long> {
    List<DocumentAnnotation> findByDocumentId(Long documentId);
    List<DocumentAnnotation> findByAgentId(String agentId);
}
