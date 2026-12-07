package com.PagoFlex.Autenticacion.Config;

import com.PagoFlex.Autenticacion.Model.Autenticacion;
import com.PagoFlex.Autenticacion.Repository.AutenticacionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Configuration
public class DatosIniciales {

    private static final String CLAVE_TEXTO_PLANO_ANTIGUA = "123456";
    private static final String CORREO_GESTOR_ANTIGUO = "gestor@pagoflex.cl";

    @Bean
    CommandLineRunner cargarCredenciales(AutenticacionRepository repository) {
        return args -> {
            migrarGestorAntiguo(repository);
            guardarSiFalta(repository, 1L, "cliente@pagoflex.cl", "Cliente#2026", "CLIENTE");
            guardarSiFalta(repository, 2L, "agente@pagoflex.cl", "Agente#2026", "AGENTE");
            guardarSiFalta(repository, 3L, "ejecutivo@pagoflex.cl", "Ejecutivo#2026", "EJECUTIVO");
        };
    }

    private void migrarGestorAntiguo(AutenticacionRepository repository) {
        if (repository.existsByCorreo("agente@pagoflex.cl")) {
            return;
        }
        repository.findByCorreo(CORREO_GESTOR_ANTIGUO).ifPresent(gestor -> {
            gestor.setCorreo("agente@pagoflex.cl");
            gestor.setRol("AGENTE");
            gestor.setClaveHash(sha256("Agente#2026"));
            repository.save(gestor);
        });
    }

    private void guardarSiFalta(AutenticacionRepository repository, Long usuarioId,
                                String correo, String clave, String rol) {
        repository.findByCorreo(correo).ifPresentOrElse(
                existente -> {
                    if (CLAVE_TEXTO_PLANO_ANTIGUA.equals(existente.getClaveHash())) {
                        existente.setClaveHash(sha256(clave));
                        repository.save(existente);
                    }
                },
                () -> repository.save(crear(usuarioId, correo, clave, rol))
        );
    }

    private Autenticacion crear(Long usuarioId, String correo, String clave, String rol) {
        Autenticacion cred = new Autenticacion();
        cred.setUsuarioId(usuarioId);
        cred.setCorreo(correo);
        cred.setClaveHash(sha256(clave));
        cred.setRol(rol);
        return cred;
    }

    static String sha256(String texto) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
