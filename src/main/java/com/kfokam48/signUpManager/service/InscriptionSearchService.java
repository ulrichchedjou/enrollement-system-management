package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InscriptionSearchService {
    
    private final InscriptionRepository inscriptionRepository;
    
    public Page<Inscription> search(
            String nom,
            String email,
            StatutInscription statut,
            LocalDate dateDebut,
            LocalDate dateFin,
            String formation,
            Integer prioriteMin,
            String agentAssigne,
            Pageable pageable) {
        
        Specification<Inscription> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (nom != null && !nom.isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("nom")), "%" + nom.toLowerCase() + "%"));
            }
            
            if (email != null && !email.isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%"));
            }
            
            if (statut != null) {
                predicates.add(cb.equal(root.get("statut"), statut));
            }
            
            if (dateDebut != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dateInscription"), dateDebut.atStartOfDay()));
            }
            
            if (dateFin != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dateInscription"), dateFin.atTime(23, 59, 59)));
            }
            
            if (formation != null && !formation.isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("formationDemandee")), "%" + formation.toLowerCase() + "%"));
            }
            
            if (prioriteMin != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("priorite"), prioriteMin));
            }
            
            if (agentAssigne != null && !agentAssigne.isEmpty()) {
                predicates.add(cb.equal(root.get("agentAssigne"), agentAssigne));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        
        return inscriptionRepository.findAll(spec, pageable);
    }
}
