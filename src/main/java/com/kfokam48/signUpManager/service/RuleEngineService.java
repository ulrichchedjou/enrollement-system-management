package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.WorkflowRule;
import com.kfokam48.signUpManager.repository.WorkflowRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuleEngineService {
    
    private final WorkflowRuleRepository ruleRepository;
    private final ExpressionParser parser = new SpelExpressionParser();
    
    public boolean evaluateRule(WorkflowRule rule, Inscription inscription) {
        try {
            StandardEvaluationContext context = new StandardEvaluationContext(inscription);
            Boolean result = parser.parseExpression(rule.getCondition()).getValue(context, Boolean.class);
            
            log.debug("Règle '{}' évaluée: {}", rule.getName(), result);
            return result != null && result;
            
        } catch (Exception e) {
            log.error("Erreur évaluation règle: {}", rule.getName(), e);
            return false;
        }
    }
    
    public void executeAction(String action, Inscription inscription) {
        log.info("Exécution action: {} pour inscription {}", action, inscription.getId());
        
        switch (action) {
            case "PRIORITY_HIGH" -> inscription.setPriorite(5);
            case "PRIORITY_LOW" -> inscription.setPriorite(1);
            case "NOTIFY_ADMIN" -> log.info("Notification admin requise");
            case "AUTO_VALIDATE" -> log.info("Validation automatique");
            case "REQUIRE_MANUAL_CHECK" -> log.info("Contrôle manuel requis");
            default -> log.warn("Action inconnue: {}", action);
        }
    }
    
    public List<WorkflowRule> getActiveRules() {
        return ruleRepository.findByActiveTrueOrderByPriorityDesc();
    }
    
    public void applyRules(Inscription inscription) {
        List<WorkflowRule> rules = getActiveRules();
        
        for (WorkflowRule rule : rules) {
            if (evaluateRule(rule, inscription)) {
                executeAction(rule.getAction(), inscription);
                log.info("Règle '{}' appliquée à l'inscription {}", rule.getName(), inscription.getId());
            }
        }
    }
}
