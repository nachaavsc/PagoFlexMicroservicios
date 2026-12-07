package com.PagoFlex.Autenticacion.Exception;

public class DatosNoCoincidenException extends RuntimeException {

    public DatosNoCoincidenException() {
        super("El correo y el teléfono no coinciden");
    }
}
