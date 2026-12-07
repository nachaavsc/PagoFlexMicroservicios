package com.PagoFlex.Usuarios.Exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("Acceso denegado");
    }
}
