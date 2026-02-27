package com.forms.ecs.controller;

import com.forms.ecs.dto.ApiResponse;
import com.forms.ecs.dto.EcsPayload;
import com.forms.ecs.dto.EcsGenerationResponse;
import com.forms.ecs.service.EcsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for ECS Client API
 * 
 * Endpoints:
 * - POST /api/ecs/submit - Submit forms for generation
 * - GET /api/ecs/status/{requestId} - Get generation status
 * - GET /api/ecs/health - Health check
 */
@Slf4j
@RestController
@RequestMapping("/api/ecs")
public class EcsController {
    
    private final EcsService ecsService;
    
    public EcsController(EcsService ecsService) {
        this.ecsService = ecsService;
    }
    
    /**
     * Submit forms for generation
     * 
     * @param ecsPayload - ECS payload from orchestration service
     * @return Generation response with request ID
     */
    @PostMapping("/submit")
    public ResponseEntity<ApiResponse> submitFormsGeneration(@RequestBody EcsPayload ecsPayload) {
        try {
            log.info("Received forms generation request from orchestration service");
            
            EcsGenerationResponse response = ecsService.submitFormsGeneration(ecsPayload);
            
            return ResponseEntity.ok(ApiResponse.builder()
                .success(true)
                .message("Forms generation request submitted successfully")
                .data(response)
                .timestamp(System.currentTimeMillis())
                .build());
                
        } catch (Exception e) {
            log.error("Error submitting forms for generation", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.builder()
                    .success(false)
                    .message("Error submitting forms for generation: " + e.getMessage())
                    .timestamp(System.currentTimeMillis())
                    .build());
        }
    }
    
    /**
     * Get generation request status
     * 
     * @param requestId - Request ID from previous submission
     * @return Current status
     */
    @GetMapping("/status/{requestId}")
    public ResponseEntity<ApiResponse> getGenerationStatus(@PathVariable String requestId) {
        try {
            log.info("Received status check for requestId: {}", requestId);
            
            EcsGenerationResponse response = ecsService.getGenerationStatus(requestId);
            
            return ResponseEntity.ok(ApiResponse.builder()
                .success(true)
                .message("Status retrieved successfully")
                .data(response)
                .timestamp(System.currentTimeMillis())
                .build());
                
        } catch (Exception e) {
            log.error("Error getting generation status", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.builder()
                    .success(false)
                    .message("Error getting status: " + e.getMessage())
                    .timestamp(System.currentTimeMillis())
                    .build());
        }
    }
    
    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse> health() {
        return ResponseEntity.ok(ApiResponse.builder()
            .success(true)
            .message("ECS Client API is healthy")
            .timestamp(System.currentTimeMillis())
            .build());
    }
}
