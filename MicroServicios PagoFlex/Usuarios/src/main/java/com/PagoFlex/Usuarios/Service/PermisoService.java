package com.PagoFlex.Usuarios.Service;

import com.PagoFlex.Usuarios.Exception.AccesoDenegadoException;
import com.PagoFlex.Usuarios.Repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Revisa los permisos según el rol guardado en la base, nunca según lo que envía la app.
 * El usuario que hace la solicitud llega en el header X-Usuario-Id.
 */
@Service
@RequiredArgsConstructor
public class PermisoService {

    public static final String CLIENTE = "CLIENTE";
    public static final String AGENTE = "AGENTE";
    public static final String EJECUTIVO = "EJECUTIVO";
    public static final Set<String> ROLES = Set.of(CLIENTE, AGENTE, EJECUTIVO);

    private final UsuarioRepository repository;

    public String rolDe(Long solicitanteId) {
        if (solicitanteId == null) {
            throw new AccesoDenegadoException();
        }
        return repository.findById(solicitanteId)
                .map(usuario -> usuario.getRol())
                .orElseThrow(AccesoDenegadoException::new);
    }

    public void exigirPersonal(Long solicitanteId) {
        if (!esPersonal(rolDe(solicitanteId))) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirEjecutivo(Long solicitanteId) {
        if (!EJECUTIVO.equals(rolDe(solicitanteId))) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirPropioOPersonal(Long solicitanteId, Long usuarioId) {
        String rol = rolDe(solicitanteId);
        if (!solicitanteId.equals(usuarioId) && !esPersonal(rol)) {
            throw new AccesoDenegadoException();
        }
    }

    public void exigirPropioOEjecutivo(Long solicitanteId, Long usuarioId) {
        String rol = rolDe(solicitanteId);
        if (!solicitanteId.equals(usuarioId) && !EJECUTIVO.equals(rol)) {
            throw new AccesoDenegadoException();
        }
    }

    private boolean esPersonal(String rol) {
        return AGENTE.equals(rol) || EJECUTIVO.equals(rol);
    }
}
