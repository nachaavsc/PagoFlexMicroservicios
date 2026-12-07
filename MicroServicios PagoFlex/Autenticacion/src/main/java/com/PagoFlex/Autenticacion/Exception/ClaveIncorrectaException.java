package com.PagoFlex.Autenticacion.Exception;

public class ClaveIncorrectaException extends RuntimeException {

    public ClaveIncorrectaException() {
        super("La clave actual no es correcta");
    }
}
