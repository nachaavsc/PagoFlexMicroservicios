package com.PagoFlex.Incidencias.Service;

import com.PagoFlex.Incidencias.Client.UsuarioFeignClient;
import com.PagoFlex.Incidencias.Exception.AccesoDenegadoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Revisa los permisos con el rol que tiene el usuario en ms-usuarios, nunca con lo que envía la app.
 * El usuario que hace la solicitud llega en el header X-Usuario-Id.
 */
@Service
@RequiredArgsConstructor
public class PermisoService {

    public static final String CLIENTE = "CLIENTE";
    public static final String AGENTE = "AGENTE";
    public static final String EJECUTIVO = "EJECUTIVO";

    private final UsuarioFeignClient usuarioFeignClient;

    public String rolDe(Long solicitanteId) {
        if (solicitanteId == null) {
            throw new AccesoDenegadoException();
        }
        try {
            Map<String, Object> usuario = usuarioFeignClient.obtenerUsuarioPorId(solicitanteId, solicitanteId);
            Object rol = usuario == null ? null : usuario.get("rol");
            if (rol == null) {
                throw new AccesoDenegadoException();
            }
            return rol.toString();
        } catch (AccesoDenegadoException e) {
            throw e;
        } catch (Exception e) {
            // Usuario inexistente o ms-usuarios sin responder: no se puede confirmar el permiso
            throw new AccesoDenegadoException();
        }
    }

    public void exigirPersonal(Long solicitanteId) {
        String rol = rolDe(solicitanteId);
        if (!AGENTE.equals(rol) && !EJECUTIVO.equals(rol)) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirAgente(Long solicitanteId) {
        if (!AGENTE.equals(rolDe(solicitanteId))) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirPropioOPersonal(Long solicitanteId, Long usuarioId) {
        String rol = rolDe(solicitanteId);
        if (!solicitanteId.equals(usuarioId) && !AGENTE.equals(rol) && !EJECUTIVO.equals(rol)) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirClienteDueno(Long solicitanteId, Long usuarioId) {
        String rol = rolDe(solicitanteId);
        if (!CLIENTE.equals(rol) || !solicitanteId.equals(usuarioId)) {
            throw new AccesoDenegadoException();
        }
    }
}
