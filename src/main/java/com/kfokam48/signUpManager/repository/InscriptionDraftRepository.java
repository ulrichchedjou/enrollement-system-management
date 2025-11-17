package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.InscriptionDraft;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InscriptionDraftRepository extends JpaRepository<InscriptionDraft, Long> {
    List<InscriptionDraft> findByUserId(String userId);
    Optional<InscriptionDraft> findByUserIdAndEmail(String userId, String email);
}
