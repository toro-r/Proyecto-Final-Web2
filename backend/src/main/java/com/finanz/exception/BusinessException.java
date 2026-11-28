package com.finanz.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Violación de una regla de negocio. Por defecto 400; puede ser 409 para conflictos. */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    /** Campo del formulario al que se refiere el error (el frontend lo muestra bajo ese campo). Puede ser null. */
    private final Map<String, String> campos;

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
        this.campos = null;
    }

    /** Error de negocio asociado a un campo concreto (400). */
    public BusinessException(String message, String campo) {
        super(message);
        this.status = HttpStatus.BAD_REQUEST;
        this.campos = Map.of(campo, message);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, String> getCampos() {
        return campos;
    }
}
