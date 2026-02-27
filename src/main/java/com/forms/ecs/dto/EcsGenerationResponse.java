package com.forms.ecs.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ECS Generation Response - Returned to orchestration service
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EcsGenerationResponse {
    private String requestId;
    private String status;             // SUBMITTED, PROCESSING, COMPLETED, FAILED
    private Object payload;
    private String message;
    private long timestamp;
}
