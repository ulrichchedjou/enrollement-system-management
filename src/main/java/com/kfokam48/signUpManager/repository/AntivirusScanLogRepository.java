package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.AntivirusScanLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;

public interface AntivirusScanLogRepository extends JpaRepository<AntivirusScanLog, Long> {
    List<AntivirusScanLog> findByInscriptionId(Long inscriptionId);
    List<AntivirusScanLog> findByDocumentId(Long documentId);
    List<AntivirusScanLog> findByCleanFalse();
    
    @Query("SELECT a FROM AntivirusScanLog a WHERE a.scanTimestamp >= :since ORDER BY a.scanTimestamp DESC")
    List<AntivirusScanLog> findRecentScans(LocalDateTime since);
}
