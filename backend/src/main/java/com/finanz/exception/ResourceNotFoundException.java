package com.finanz.exception;

/** 404: el recurso no existe o no pertenece al usuario autenticado (no se revela cuál de los dos). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
