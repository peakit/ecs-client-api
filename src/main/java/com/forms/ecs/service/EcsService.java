package com.forms.ecs.service;

import com.forms.ecs.dto.EcsGenerationResponse;
import com.forms.ecs.dto.EcsPayload;

/**
 * Service interface for ECS operations
 */
public interface EcsService {
    
    /**
     * Submit forms for generation
     * 
     * @param ecsPayload - Aggregated payload from orchestration service
     * @return Generation response with request ID and status
     */
    EcsGenerationResponse submitFormsGeneration(EcsPayload ecsPayload);
    
    /**
     * Get the status of a generation request
     * 
     * @param requestId - Request ID from previous submission
     * @return Current status of the request
     */
    EcsGenerationResponse getGenerationStatus(String requestId);
}
