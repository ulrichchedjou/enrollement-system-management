package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.LocalDateTime;
import java.util.List;

public interface InscriptionRepository extends JpaRepository<Inscription, Long>, JpaSpecificationExecutor<Inscription> {
    boolean existsByEmail(String email);
    Inscription findByEmail(String email);
    
    List<Inscription> findByStatutAndDateAttributionBefore(StatutInscription statut, LocalDateTime date);
    List<Inscription> findByAgentAssigneAndStatut(String agent, StatutInscription statut);
    List<Inscription> findByStatutOrderByPrioriteDesc(StatutInscription statut);
    
    long countByDateInscriptionAfter(LocalDateTime date);
    long countByStatut(StatutInscription statut);
}