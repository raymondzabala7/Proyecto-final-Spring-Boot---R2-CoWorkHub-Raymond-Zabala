package com.coworkhub.business.exception;

/** Datos con formato o contenido inválido que no cubre Bean Validation: responde 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
