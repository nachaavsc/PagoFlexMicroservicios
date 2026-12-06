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

    // Versiones anteriores guardaban esta clave sin cifrar
    private static final String CLAVE_TEXTO_PLANO_ANTIGUA = "123456";

    @Bean
    CommandLineRunner cargarCredenciales(AutenticacionRepository repository) {
        return args -> {
            guardarSiFalta(repository, 1L, "cliente@pagoflex.cl", "Cliente#2026", "CLIENTE");
            guardarSiFalta(repository, 2L, "gestor@pagoflex.cl", "Gestor#2026", "GESTOR");
        };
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

    // Mismo formato que Hash.sha256 de la app: hex en minusculas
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
