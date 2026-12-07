package com.PagoFlex.Autenticacion.Exception;

/** El teléfono no corresponde al correo al recuperar la clave. Se responde 400. */
public class DatosNoCoincidenException extends RuntimeException {

    public DatosNoCoincidenException() {
        super("El correo y el teléfono no coinciden");
    }
}
