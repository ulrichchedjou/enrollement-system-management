package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.entity.WorkflowSLA;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WorkflowSLARepository extends JpaRepository<WorkflowSLA, Long> {
    Optional<WorkflowSLA> findByEtapeAndActiveTrue(StatutInscription etape);
}
