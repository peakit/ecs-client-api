package com.forms.ecs.service;

import com.forms.ecs.client.EcsRequestBuilderClient;
import com.forms.ecs.dto.EcsPayload;
import com.forms.ecs.dto.EcsGenerationResponse;
import com.forms.ecs.exception.EcsClientApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for ECS operations
 * 
 * Responsibilities:
 * 1. Validate incoming ECS payloads
 * 2. Call ecs-request-builder to finalize the payload
 * 3. Simulate or perform actual PubAPI submission (mocked for now)
 * 4. Return generation request ID and status
 */
@Slf4j
@Service
public class EcsServiceImpl implements EcsService {
    
    private final EcsRequestBuilderClient ecsRequestBuilderClient;
    
    // In-memory storage for request status (replace with database in production)
    private final Map<String, EcsGenerationResponse> requestStatusMap = new HashMap<>();
    
    public EcsServiceImpl(EcsRequestBuilderClient ecsRequestBuilderClient) {
        this.ecsRequestBuilderClient = ecsRequestBuilderClient;
    }
    
    @Override
    public EcsGenerationResponse submitFormsGeneration(EcsPayload ecsPayload) {
        try {
            log.info("Processing forms generation request: {}", ecsPayload.getOrchestrationId());
            
            // Validate payload
            validateEcsPayload(ecsPayload);
            
            // Step 1: Call ecs-request-builder to build final payload
            log.info("Calling ecs-request-builder to finalize payload");
            Map<String, Object> finalizedPayload = ecsRequestBuilderClient.buildFinalPayload(ecsPayload);
            
            // Step 2: Generate unique request ID
            String requestId = generateRequestId(ecsPayload.getOrchestrationId());
            
            // Step 3: Simulate PubAPI submission (mock)
            log.info("Simulating PubAPI submission with requestId: {}", requestId);
            // In production, this would call actual PubAPI
            // For now, we mock the submission
            simulatePubApiSubmission(requestId, finalizedPayload);
            
            // Step 4: Build response
            EcsGenerationResponse response = EcsGenerationResponse.builder()
                .requestId(requestId)
                .status("SUBMITTED")
                .payload(finalizedPayload)
                .message("Forms generation request submitted successfully")
                .timestamp(System.currentTimeMillis())
                .build();
            
            // Store response for status lookup
            requestStatusMap.put(requestId, response);
            
            log.info("Forms generation request processed successfully. RequestId: {}", requestId);
            
            return response;
            
        } catch (Exception e) {
            log.error("Error processing forms generation request", e);
            throw new EcsClientApiException("Failed to submit forms for generation: " + e.getMessage(), e);
        }
    }
    
    @Override
    public EcsGenerationResponse getGenerationStatus(String requestId) {
        try {
            log.info("Getting status for request: {}", requestId);
            
            if (StringUtils.isBlank(requestId)) {
                throw new EcsClientApiException("RequestId cannot be blank");
            }
            
            // Check local cache first
            EcsGenerationResponse cachedResponse = requestStatusMap.get(requestId);
            if (cachedResponse != null) {
                return cachedResponse;
            }
            
            // Try to get from ecs-request-builder
            Map<String, Object> status = ecsRequestBuilderClient.getRequestStatus(requestId);
            
            return EcsGenerationResponse.builder()
                .requestId(requestId)
                .status((String) status.getOrDefault("status", "UNKNOWN"))
                .message((String) status.getOrDefault("message", "Status unknown"))
                .timestamp(System.currentTimeMillis())
                .build();
                
        } catch (Exception e) {
            log.error("Error getting generation status", e);
            throw new EcsClientApiException("Failed to get generation status: " + e.getMessage(), e);
        }
    }
    
    /**
     * Validates the ECS payload
     */
    private void validateEcsPayload(EcsPayload ecsPayload) {
        if (ecsPayload == null) {
            throw new EcsClientApiException("EcsPayload cannot be null");
        }
        
        if (StringUtils.isBlank(ecsPayload.getOrchestrationId())) {
            throw new EcsClientApiException("OrchestrationId cannot be blank");
        }

        if (ecsPayload.getForms() == null) {
            throw new EcsClientApiException("Forms data cannot be null");
        }
        
        log.debug("EcsPayload validation successful");
    }
    
    /**
     * Generates a unique request ID
     */
    private String generateRequestId(String orchestrationId) {
        String uuid = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "REQ-" + orchestrationId.substring(0, Math.min(8, orchestrationId.length())).toUpperCase() + "-" + uuid;
    }
    
    /**
     * Simulates PubAPI submission
     * In production, this would call the actual PubAPI
     */
    private void simulatePubApiSubmission(String requestId, Map<String, Object> payload) {
        log.info("Simulating PubAPI submission for requestId: {}", requestId);
        // Mock implementation - add delay to simulate network call
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted during simulated PubAPI submission");
        }
    }
}
