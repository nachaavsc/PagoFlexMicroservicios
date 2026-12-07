package com.PagoFlex.Incidencias.Exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("Acceso denegado");
    }
}
