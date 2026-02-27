package com.forms.ecs.exception;

/**
 * Exception for ECS Client API errors
 */
public class EcsClientApiException extends RuntimeException {
    
    public EcsClientApiException(String message) {
        super(message);
    }
    
    public EcsClientApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
