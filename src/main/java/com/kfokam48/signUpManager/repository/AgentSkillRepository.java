package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.AgentSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentSkillRepository extends JpaRepository<AgentSkill, Long> {
    List<AgentSkill> findByAgentId(Long agentId);
    List<AgentSkill> findByAgentIdAndActiveTrue(Long agentId);
    List<AgentSkill> findBySkillName(String skillName);
}
