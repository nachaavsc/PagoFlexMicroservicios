package com.PagoFlex.Autenticacion.Config;

import com.PagoFlex.Autenticacion.Model.Autenticacion;
import com.PagoFlex.Autenticacion.Repository.AutenticacionRepository;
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

    // SHA-256 en hex, el mismo valor que envia la app con Hash.sha256
    private static final String HASH_CLIENTE = "8365e65c6f5fc356b83cde53f7c7265860750518859e950ede5f94f9ef7827a6";
    private static final String HASH_AGENTE = "5be7ee2d0744a22b7094edb0049fd28de2855b1e33da635aa09d49deca56b1f2";
    private static final String HASH_EJECUTIVO = "34d2eac69c2d85bfdd6fc142417075fe63baf811c17940710f629bfaaaaffaea";

    @Mock
    private AutenticacionRepository repository;

    private CommandLineRunner runner;

    @BeforeEach
    void setUp() {
        runner = new DatosIniciales().cargarCredenciales(repository);
    }

    @Test
    void sha256_generaElMismoHexQueLaApp() {
        assertEquals("8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92",
                DatosIniciales.sha256("123456"));
        assertEquals(HASH_CLIENTE, DatosIniciales.sha256("Cliente#2026"));
        assertEquals(HASH_AGENTE, DatosIniciales.sha256("Agente#2026"));
        assertEquals(HASH_EJECUTIVO, DatosIniciales.sha256("Ejecutivo#2026"));
    }

    @Test
    void baseVacia_creaClienteAgenteYEjecutivoConClaveCifrada() throws Exception {
        when(repository.findByCorreo(anyString())).thenReturn(Optional.empty());
        ArgumentCaptor<Autenticacion> captor = ArgumentCaptor.forClass(Autenticacion.class);

        runner.run();

        verify(repository, times(3)).save(captor.capture());
        List<Autenticacion> creadas = captor.getAllValues();
        assertCredencial(creadas.get(0), 1L, "cliente@pagoflex.cl", "CLIENTE", HASH_CLIENTE);
        assertCredencial(creadas.get(1), 2L, "agente@pagoflex.cl", "AGENTE", HASH_AGENTE);
        assertCredencial(creadas.get(2), 3L, "ejecutivo@pagoflex.cl", "EJECUTIVO", HASH_EJECUTIVO);
    }

    @Test
    void baseConGestorAntiguo_loConvierteEnAgenteConSuClave() throws Exception {
        Autenticacion gestor = credencial("gestor@pagoflex.cl", DatosIniciales.sha256("Gestor#2026"));
        gestor.setUsuarioId(2L);
        gestor.setRol("GESTOR");
        when(repository.existsByCorreo("agente@pagoflex.cl")).thenReturn(false);
        when(repository.findByCorreo("gestor@pagoflex.cl")).thenReturn(Optional.of(gestor));
        when(repository.findByCorreo("cliente@pagoflex.cl")).thenReturn(Optional.of(credencial("cliente@pagoflex.cl", HASH_CLIENTE)));
        when(repository.findByCorreo("agente@pagoflex.cl")).thenReturn(Optional.of(gestor));
        when(repository.findByCorreo("ejecutivo@pagoflex.cl")).thenReturn(Optional.of(credencial("ejecutivo@pagoflex.cl", HASH_EJECUTIVO)));

        runner.run();

        verify(repository, times(1)).save(any());
        verify(repository).save(gestor);
        assertCredencial(gestor, 2L, "agente@pagoflex.cl", "AGENTE", HASH_AGENTE);
    }

    @Test
    void credencialConClaveAntiguaEnTextoPlano_seActualizaConHash() throws Exception {
        Autenticacion antigua = credencial("cliente@pagoflex.cl", "123456");
        when(repository.existsByCorreo("agente@pagoflex.cl")).thenReturn(true);
        when(repository.findByCorreo("cliente@pagoflex.cl")).thenReturn(Optional.of(antigua));
        when(repository.findByCorreo("agente@pagoflex.cl")).thenReturn(Optional.of(credencial("agente@pagoflex.cl", HASH_AGENTE)));
        when(repository.findByCorreo("ejecutivo@pagoflex.cl")).thenReturn(Optional.of(credencial("ejecutivo@pagoflex.cl", HASH_EJECUTIVO)));

        runner.run();

        verify(repository, times(1)).save(any());
        verify(repository).save(antigua);
        assertEquals(HASH_CLIENTE, antigua.getClaveHash());
    }

    @Test
    void credencialesYaCifradas_noSeModifican() throws Exception {
        Autenticacion cliente = credencial("cliente@pagoflex.cl", DatosIniciales.sha256("OtraClave#1"));
        when(repository.existsByCorreo("agente@pagoflex.cl")).thenReturn(true);
        when(repository.findByCorreo("cliente@pagoflex.cl")).thenReturn(Optional.of(cliente));
        when(repository.findByCorreo("agente@pagoflex.cl")).thenReturn(Optional.of(credencial("agente@pagoflex.cl", HASH_AGENTE)));
        when(repository.findByCorreo("ejecutivo@pagoflex.cl")).thenReturn(Optional.of(credencial("ejecutivo@pagoflex.cl", HASH_EJECUTIVO)));

        runner.run();

        verify(repository, never()).save(any());
        verify(repository, never()).findByCorreo("gestor@pagoflex.cl");
        assertEquals(DatosIniciales.sha256("OtraClave#1"), cliente.getClaveHash());
    }

    private void assertCredencial(Autenticacion cred, Long usuarioId, String correo, String rol, String hash) {
        assertEquals(usuarioId, cred.getUsuarioId());
        assertEquals(correo, cred.getCorreo());
        assertEquals(rol, cred.getRol());
        assertEquals(hash, cred.getClaveHash());
    }

    private Autenticacion credencial(String correo, String claveHash) {
        Autenticacion cred = new Autenticacion();
        cred.setCorreo(correo);
        cred.setClaveHash(claveHash);
        return cred;
    }
}
