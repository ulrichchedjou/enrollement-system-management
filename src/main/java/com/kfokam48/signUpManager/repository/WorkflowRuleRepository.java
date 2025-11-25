package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.WorkflowRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WorkflowRuleRepository extends JpaRepository<WorkflowRule, Long> {
    List<WorkflowRule> findByActiveTrueOrderByPriorityDesc();
    List<WorkflowRule> findByTypeAndActiveTrue(WorkflowRule.RuleType type);
}
