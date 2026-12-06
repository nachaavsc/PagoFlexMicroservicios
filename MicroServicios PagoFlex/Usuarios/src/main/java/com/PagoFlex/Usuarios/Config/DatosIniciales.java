package com.PagoFlex.Usuarios.Config;

import com.PagoFlex.Usuarios.Model.Usuario;
import com.PagoFlex.Usuarios.Repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatosIniciales {

    // Versiones anteriores tenían un único rol GESTOR; ahora ese usuario pasa a ser el agente
    private static final String CORREO_GESTOR_ANTIGUO = "gestor@pagoflex.cl";

    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository repository) {
        return args -> {
            migrarGestorAntiguo(repository);
            // En una base vacía este orden deja los ids 1, 2 y 3 que usa ms-autenticacion
            guardarSiFalta(repository, "Camila Rojas", "cliente@pagoflex.cl", "+56912345678", "CLIENTE");
            guardarSiFalta(repository, "Matías Fuentes", "agente@pagoflex.cl", "+56987654321", "AGENTE");
            guardarSiFalta(repository, "Valentina Soto", "ejecutivo@pagoflex.cl", "+56955554444", "EJECUTIVO");
        };
    }

    private void migrarGestorAntiguo(UsuarioRepository repository) {
        if (repository.existsByCorreo("agente@pagoflex.cl")) {
            return;
        }
        repository.findByCorreo(CORREO_GESTOR_ANTIGUO).ifPresent(gestor -> {
            gestor.setCorreo("agente@pagoflex.cl");
            gestor.setRol("AGENTE");
            repository.save(gestor);
        });
    }

    private void guardarSiFalta(UsuarioRepository repository, String nombre, String correo,
                                String telefono, String rol) {
        if (!repository.existsByCorreo(correo)) {
            repository.save(crear(nombre, correo, telefono, rol));
        }
    }

    private Usuario crear(String nombre, String correo, String telefono, String rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setTelefono(telefono);
        usuario.setRol(rol);
        return usuario;
    }
}
