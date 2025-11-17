package com.kfokam48.signUpManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.util.Map;
import java.util.List;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class IntegrationService {
    
    private final WebClient webClient = WebClient.builder().build();
    
    public Mono<Boolean> validateEmail(String email) {
        return webClient.get()
            .uri("https://api.hunter.io/v2/email-verifier?email={email}&api_key={key}", 
                email, "demo-key")
            .retrieve()
            .bodyToMono(Map.class)
            .map(response -> {
                String result = (String) ((Map<?, ?>) response.get("data")).get("result");
                boolean valid = "deliverable".equals(result);
                log.info("Validation email {} : {}", email, valid);
                return valid;
            })
            .onErrorReturn(false);
    }
    
    public Mono<List<String>> autocompleteEtablissement(String query) {
        return webClient.get()
            .uri("https://api.education.gouv.fr/etablissements?q={query}", query)
            .retrieve()
            .bodyToMono(Map.class)
            .map(response -> {
                List<Map<String, Object>> etablissements = (List<Map<String, Object>>) response.get("etablissements");
                return etablissements.stream()
                    .map(etab -> (String) etab.get("nom"))
                    .limit(10)
                    .toList();
            })
            .doOnSuccess(results -> log.info("Autocomplete établissement pour '{}': {} résultats", query, results.size()))
            .onErrorReturn(List.of());
    }
    
    public Mono<Map<String, Object>> geolocateAddress(String address) {
        return webClient.get()
            .uri("https://api-adresse.data.gouv.fr/search/?q={address}", address)
            .retrieve()
            .bodyToMono(Map.class)
            .map(response -> {
                @SuppressWarnings("unchecked")
                Map<String, Object> typedResponse = (Map<String, Object>) response;
                List<Map<String, Object>> features = (List<Map<String, Object>>) typedResponse.get("features");
                if (!features.isEmpty()) {
                    Map<String, Object> firstResult = features.get(0);
                    Map<String, Object> properties = (Map<String, Object>) firstResult.get("properties");
                    List<Double> coordinates = (List<Double>) ((Map<String, Object>) firstResult.get("geometry")).get("coordinates");
                    
                    return Map.<String, Object>of(
                        "label", properties.get("label"),
                        "longitude", coordinates.get(0),
                        "latitude", coordinates.get(1)
                    );
                }
                return Map.<String, Object>of();
            })
            .doOnSuccess(result -> log.info("Géolocalisation pour '{}': {}", address, result))
            .onErrorReturn(Map.<String, Object>of());
    }
    
    public Mono<Void> syncToCRM(Long inscriptionId, Map<String, Object> data) {
        return webClient.post()
            .uri("https://api.crm-example.com/contacts")
            .header("Authorization", "Bearer demo-token")
            .bodyValue(data)
            .retrieve()
            .bodyToMono(Void.class)
            .doOnSuccess(v -> log.info("Inscription {} synchronisée avec CRM", inscriptionId))
            .onErrorResume(e -> {
                log.error("Erreur sync CRM pour inscription {}: {}", inscriptionId, e.getMessage());
                return Mono.empty();
            });
    }
}