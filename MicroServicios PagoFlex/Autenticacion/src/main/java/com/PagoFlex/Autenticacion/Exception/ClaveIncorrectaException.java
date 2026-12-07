package com.PagoFlex.Autenticacion.Exception;

/** La clave actual enviada no corresponde a la guardada (o el correo no existe). Se responde 401. */
public class ClaveIncorrectaException extends RuntimeException {

    public ClaveIncorrectaException() {
        super("La clave actual no es correcta");
    }
}
