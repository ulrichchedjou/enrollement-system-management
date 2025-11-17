package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.InscriptionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InscriptionHistoryRepository extends JpaRepository<InscriptionHistory, Long> {
    List<InscriptionHistory> findByInscriptionIdOrderByChangedAtDesc(Long inscriptionId);
    List<InscriptionHistory> findByChangedBy(String changedBy);
}
