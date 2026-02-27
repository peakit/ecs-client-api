package com.forms.ecs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ECS Client API Application
 * 
 * This service receives form generation requests from the orchestration service
 * and coordinates with the ECS request builder to process them.
 * 
 * Service runs on: http://localhost:8093
 * 
 * Architecture:
 * - Orchestration Service → calls this service via REST
 * - This service → calls ecs-request-builder internally
 * - ecs-request-builder → calls PubAPI (mocked/actual)
 */
@SpringBootApplication
public class EcsClientApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcsClientApiApplication.class, args);
    }
}
