package com.PagoFlex.Usuarios.Config;

import com.PagoFlex.Usuarios.Model.Usuario;
import com.PagoFlex.Usuarios.Repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private UsuarioRepository repository;

    private CommandLineRunner runner;

    @BeforeEach
    void setUp() {
        runner = new DatosIniciales().cargarUsuarios(repository);
    }

    @Test
    void baseVacia_creaClienteAgenteYEjecutivoEnOrden() throws Exception {
        when(repository.existsByCorreo(anyString())).thenReturn(false);
        when(repository.findByCorreo("gestor@pagoflex.cl")).thenReturn(Optional.empty());
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);

        runner.run();

        verify(repository, times(3)).save(captor.capture());
        List<Usuario> creados = captor.getAllValues();
        assertEquals("cliente@pagoflex.cl", creados.get(0).getCorreo());
        assertEquals("CLIENTE", creados.get(0).getRol());
        assertEquals("+56912345678", creados.get(0).getTelefono());
        assertEquals("agente@pagoflex.cl", creados.get(1).getCorreo());
        assertEquals("AGENTE", creados.get(1).getRol());
        assertEquals("Matías Fuentes", creados.get(1).getNombre());
        assertEquals("ejecutivo@pagoflex.cl", creados.get(2).getCorreo());
        assertEquals("EJECUTIVO", creados.get(2).getRol());
        assertEquals("Valentina Soto", creados.get(2).getNombre());
    }

    @Test
    void baseConGestorAntiguo_loConvierteEnAgenteSinDuplicar() throws Exception {
        Usuario gestor = new Usuario();
        gestor.setId(2L);
        gestor.setCorreo("gestor@pagoflex.cl");
        gestor.setRol("GESTOR");
        when(repository.existsByCorreo("agente@pagoflex.cl")).thenReturn(false, true);
        when(repository.existsByCorreo("cliente@pagoflex.cl")).thenReturn(true);
        when(repository.existsByCorreo("ejecutivo@pagoflex.cl")).thenReturn(false);
        when(repository.findByCorreo("gestor@pagoflex.cl")).thenReturn(Optional.of(gestor));
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);

        runner.run();

        verify(repository, times(2)).save(captor.capture());
        assertEquals(2L, captor.getAllValues().get(0).getId());
        assertEquals("agente@pagoflex.cl", gestor.getCorreo());
        assertEquals("AGENTE", gestor.getRol());
        assertEquals("ejecutivo@pagoflex.cl", captor.getAllValues().get(1).getCorreo());
    }

    @Test
    void baseCompleta_noCreaNada() throws Exception {
        when(repository.existsByCorreo(anyString())).thenReturn(true);

        runner.run();

        verify(repository, never()).save(any());
    }
}
