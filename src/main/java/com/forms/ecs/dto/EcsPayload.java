package com.forms.ecs.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ECS Payload - Received from orchestration service
 * Contains aggregated form data ready for generation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EcsPayload {
    private String orchestrationId;
    private String bindStage;
    private String tenant;
    private Object forms;              // Form definitions and field values
    private Object distribute;         // Distribution configuration
    private Object packageConfig;      // Packaging configuration
    private Object contextData;        // Additional context
}
