package com.kfokam48.signUpManager.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
@Slf4j
public class EmailService {
    
    private final Map<String, String> templates = Map.of(
        "welcome", """
            <mjml>
              <mj-body>
                <mj-section background-color="#f4f4f4" padding="20px">
                  <mj-column>
                    <mj-text font-size="24px" color="#2c3e50" align="center">
                      Bienvenue {{nom}} {{prenom}} !
                    </mj-text>
                    <mj-text font-size="16px" line-height="24px">
                      Votre inscription a été reçue avec succès.
                    </mj-text>
                    <mj-text font-size="14px" color="#7f8c8d">
                      Numéro de dossier: {{inscriptionId}}
                    </mj-text>
                    <mj-text font-size="14px">
                      Prochaines étapes:
                      • Pré-validation automatique (≈2 minutes)
                      • Attribution à un agent
                      • Contrôle manuel des documents
                    </mj-text>
                    <mj-button background-color="#3498db" href="{{portalUrl}}">
                      Suivre mon dossier
                    </mj-button>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>""",
        "validation", """
            <mjml>
              <mj-body>
                <mj-section>
                  <mj-column>
                    <mj-text>Félicitations {{nom}} {{prenom}}</mj-text>
                    <mj-text>Votre inscription a été validée.</mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>"""
    );
    
    public void sendEmail(String to, String template, Map<String, String> variables) {
        String content = templates.get(template);
        for (Map.Entry<String, String> var : variables.entrySet()) {
            content = content.replace("{{" + var.getKey() + "}}", var.getValue());
        }
        
        // Conversion MJML vers HTML (simulation)
        String htmlContent = convertMjmlToHtml(content);
        
        log.info("Email HTML envoyé à {} avec template {}", to, template);
        log.debug("Contenu: {}", htmlContent);
        // Simulation d'envoi - remplacer par vraie implémentation SMTP
    }
    
    private String convertMjmlToHtml(String mjml) {
        // Simulation conversion MJML -> HTML
        return mjml.replaceAll("<mj-.*?>", "<div>")
                  .replaceAll("</mj-.*?>", "</div>");
    }
}