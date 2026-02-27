package com.forms.ecs.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.forms.ecs.dto.EcsPayload;
import com.forms.ecs.exception.EcsRequestBuilderException;

import lombok.extern.slf4j.Slf4j;

/**
 * HTTP client for ECS Request Builder service (separate, independently deployed service)
 * 
 * Responsibilities:
 * - Receives ECS payload from this service
 * - Finalizes payload structure according to PubAPI requirements
 * - Returns structured payload ready for PubAPI submission
 * 
 * Note: ecs-request-builder is called internally by this service (ecs-client-api)
 * The orchestration service does NOT directly call ecs-request-builder
 */
@Slf4j
@Component
public class EcsRequestBuilderClient {
    
    @Value("${services.ecs-request-builder.url}")
    private String ecsRequestBuilderUrl;
    
    @Value("${services.ecs-request-builder.connect-timeout:10000}")
    private int connectTimeout;
    
    @Value("${services.ecs-request-builder.read-timeout:30000}")
    private int readTimeout;
    
    private final RestTemplate restTemplate;
    
    public EcsRequestBuilderClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
    
    /**
     * Calls ecs-request-builder to build the final payload
     * 
     * @param ecsPayload - Aggregated payload from orchestration
     * @return Built payload ready for PubAPI
     */
    public Map<String, Object> buildFinalPayload(EcsPayload ecsPayload) {
        try {
            log.info("Calling ecs-request-builder to build final payload for orchestration: {}", 
                ecsPayload.getOrchestrationId());
            
            String url = ecsRequestBuilderUrl + "/api/request-builder/build";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<EcsPayload> request = new HttpEntity<>(ecsPayload, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.info("Successfully built final payload from ecs-request-builder");
                return response.getBody();
            } else {
                throw new EcsRequestBuilderException(
                    "ecs-request-builder returned unsuccessful status: " + response.getStatusCode());
            }
            
        } catch (RestClientException e) {
            log.error("Failed to call ecs-request-builder service", e);
            throw new EcsRequestBuilderException(
                "Failed to build final payload: " + e.getMessage(), e);
        }
    }
    
    /**
     * Gets the status of a previously submitted request
     */
    public Map<String, Object> getRequestStatus(String requestId) {
        try {
            log.info("Getting status for request: {}", requestId);
            
            String url = ecsRequestBuilderUrl + "/api/request-builder/status/" + requestId;
            
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            } else {
                throw new EcsRequestBuilderException(
                    "ecs-request-builder returned unsuccessful status: " + response.getStatusCode());
            }
            
        } catch (RestClientException e) {
            log.error("Failed to get request status from ecs-request-builder", e);
            throw new EcsRequestBuilderException(
                "Failed to get request status: " + e.getMessage(), e);
        }
    }
}
