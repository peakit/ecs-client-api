package com.forms.ecs.exception;

/**
 * Exception for ECS Request Builder integration errors
 */
public class EcsRequestBuilderException extends RuntimeException {
    
    public EcsRequestBuilderException(String message) {
        super(message);
    }
    
    public EcsRequestBuilderException(String message, Throwable cause) {
        super(message, cause);
    }
}
