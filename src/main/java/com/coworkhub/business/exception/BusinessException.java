package com.coworkhub.business.exception;

/** Violación de una regla de negocio o duplicado: responde 409. */
public class BusinessException extends RuntimeException {
    private final String code;

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
