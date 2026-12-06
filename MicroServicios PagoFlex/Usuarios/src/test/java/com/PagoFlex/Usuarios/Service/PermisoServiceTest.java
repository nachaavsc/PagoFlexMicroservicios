package com.PagoFlex.Usuarios.Service;

import com.PagoFlex.Usuarios.Exception.AccesoDenegadoException;
import com.PagoFlex.Usuarios.Model.Usuario;
import com.PagoFlex.Usuarios.Repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PermisoServiceTest {

    @Mock
    private UsuarioRepository repository;

    @InjectMocks
    private PermisoService permisos;

    @BeforeEach
    void setUp() {
        lenient().when(repository.findById(1L)).thenReturn(Optional.of(usuario(1L, "CLIENTE")));
        lenient().when(repository.findById(2L)).thenReturn(Optional.of(usuario(2L, "AGENTE")));
        lenient().when(repository.findById(3L)).thenReturn(Optional.of(usuario(3L, "EJECUTIVO")));
        lenient().when(repository.findById(99L)).thenReturn(Optional.empty());
    }

    @Test
    void rolDe_leeElRolGuardadoEnLaBase() {
        assertEquals("CLIENTE", permisos.rolDe(1L));
        assertEquals("AGENTE", permisos.rolDe(2L));
        assertEquals("EJECUTIVO", permisos.rolDe(3L));
    }

    @Test
    void rolDe_sinHeaderOUsuarioInexistente_deniegaAcceso() {
        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class, () -> permisos.rolDe(null));
        assertEquals("Acceso denegado", ex.getMessage());
        assertThrows(AccesoDenegadoException.class, () -> permisos.rolDe(99L));
    }

    @Test
    void exigirPersonal_permiteAgenteYEjecutivo_niegaCliente() {
        assertDoesNotThrow(() -> permisos.exigirPersonal(2L));
        assertDoesNotThrow(() -> permisos.exigirPersonal(3L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirPersonal(1L));
    }

    @Test
    void exigirEjecutivo_soloPermiteEjecutivo() {
        assertDoesNotThrow(() -> permisos.exigirEjecutivo(3L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirEjecutivo(2L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirEjecutivo(1L));
    }

    @Test
    void exigirPropioOPersonal_clienteSoloSusDatos() {
        assertDoesNotThrow(() -> permisos.exigirPropioOPersonal(1L, 1L));
        assertDoesNotThrow(() -> permisos.exigirPropioOPersonal(2L, 1L));
        assertDoesNotThrow(() -> permisos.exigirPropioOPersonal(3L, 1L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirPropioOPersonal(1L, 5L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirPropioOPersonal(null, 1L));
    }

    @Test
    void exigirPropioOEjecutivo_agenteNoEditaPerfilesAjenos() {
        assertDoesNotThrow(() -> permisos.exigirPropioOEjecutivo(1L, 1L));
        assertDoesNotThrow(() -> permisos.exigirPropioOEjecutivo(2L, 2L));
        assertDoesNotThrow(() -> permisos.exigirPropioOEjecutivo(3L, 1L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirPropioOEjecutivo(2L, 1L));
        assertThrows(AccesoDenegadoException.class, () -> permisos.exigirPropioOEjecutivo(1L, 2L));
    }

    private Usuario usuario(Long id, String rol) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setRol(rol);
        return usuario;
    }
}
