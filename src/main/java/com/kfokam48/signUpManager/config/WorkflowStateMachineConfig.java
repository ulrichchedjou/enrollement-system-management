package com.kfokam48.signUpManager.config;

import com.kfokam48.signUpManager.entity.StatutInscription;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.StateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

@Configuration
@EnableStateMachineFactory
@Slf4j
public class WorkflowStateMachineConfig extends StateMachineConfigurerAdapter<StatutInscription, WorkflowEvent> {
    
    @Override
    public void configure(StateMachineStateConfigurer<StatutInscription, WorkflowEvent> states) throws Exception {
        states
            .withStates()
            .initial(StatutInscription.SOUMISE)
            .state(StatutInscription.PRE_VALIDATION)
            .state(StatutInscription.CONTROLE_MANUEL)
            .end(StatutInscription.VALIDEE)
            .end(StatutInscription.REJETEE);
    }
    
    @Override
    public void configure(StateMachineTransitionConfigurer<StatutInscription, WorkflowEvent> transitions) throws Exception {
        transitions
            .withExternal()
                .source(StatutInscription.SOUMISE)
                .target(StatutInscription.PRE_VALIDATION)
                .event(WorkflowEvent.START_VALIDATION)
            .and()
            .withExternal()
                .source(StatutInscription.PRE_VALIDATION)
                .target(StatutInscription.CONTROLE_MANUEL)
                .event(WorkflowEvent.ASSIGN_AGENT)
            .and()
            .withExternal()
                .source(StatutInscription.CONTROLE_MANUEL)
                .target(StatutInscription.VALIDEE)
                .event(WorkflowEvent.APPROVE)
            .and()
            .withExternal()
                .source(StatutInscription.CONTROLE_MANUEL)
                .target(StatutInscription.REJETEE)
                .event(WorkflowEvent.REJECT)
            .and()
            .withExternal()
                .source(StatutInscription.PRE_VALIDATION)
                .target(StatutInscription.REJETEE)
                .event(WorkflowEvent.AUTO_REJECT);
    }
    
    public enum WorkflowEvent {
        START_VALIDATION,
        ASSIGN_AGENT,
        APPROVE,
        REJECT,
        AUTO_REJECT
    }
}
