package com.PagoFlex.Compromisos.Exception;

/**
 * El usuario que hace la solicitud (header X-Usuario-Id) no tiene permiso para esta acción.
 * Se responde con 403.
 */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("Acceso denegado");
    }
}
