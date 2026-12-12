package com.coworkhub.business.exception;

/** Usuario o contraseña incorrectos: responde 401. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Usuario o contraseña incorrectos");
    }
}
