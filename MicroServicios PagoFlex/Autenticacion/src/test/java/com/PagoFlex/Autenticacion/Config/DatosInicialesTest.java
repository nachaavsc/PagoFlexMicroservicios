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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private AutenticacionRepository repository;

    private CommandLineRunner runner;

    @BeforeEach
    void setUp() {
        runner = new DatosIniciales().cargarCredenciales(repository);
    }

    // SHA-256 en hex, el mismo valor que envia la app con Hash.sha256
    private static final String HASH_CLIENTE = "8365e65c6f5fc356b83cde53f7c7265860750518859e950ede5f94f9ef7827a6";
    private static final String HASH_GESTOR = "578f123cefac46429b0680fd1707a87f72ef49dbc33e9354d62892b4c30848df";

    @Test
    void sha256_generaElMismoHexQueLaApp() {
        assertEquals("8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92",
                DatosIniciales.sha256("123456"));
        assertEquals(HASH_CLIENTE, DatosIniciales.sha256("Cliente#2026"));
        assertEquals(HASH_GESTOR, DatosIniciales.sha256("Gestor#2026"));
    }

    @Test
    void baseVacia_creaClienteYGestorConClaveCifrada() throws Exception {
        when(repository.findByCorreo(any())).thenReturn(Optional.empty());
        ArgumentCaptor<Autenticacion> captor = ArgumentCaptor.forClass(Autenticacion.class);

        runner.run();

        verify(repository, times(2)).save(captor.capture());
        List<Autenticacion> creadas = captor.getAllValues();
        assertEquals("CLIENTE", creadas.get(0).getRol());
        assertEquals(1L, creadas.get(0).getUsuarioId());
        assertEquals("cliente@pagoflex.cl", creadas.get(0).getCorreo());
        assertEquals(HASH_CLIENTE, creadas.get(0).getClaveHash());
        assertEquals("GESTOR", creadas.get(1).getRol());
        assertEquals(2L, creadas.get(1).getUsuarioId());
        assertEquals("gestor@pagoflex.cl", creadas.get(1).getCorreo());
        assertEquals(HASH_GESTOR, creadas.get(1).getClaveHash());
    }

    @Test
    void credencialConClaveAntiguaEnTextoPlano_seActualizaConHash() throws Exception {
        Autenticacion antigua = credencial("cliente@pagoflex.cl", "123456");
        when(repository.findByCorreo("cliente@pagoflex.cl")).thenReturn(Optional.of(antigua));
        when(repository.findByCorreo("gestor@pagoflex.cl"))
                .thenReturn(Optional.of(credencial("gestor@pagoflex.cl", HASH_GESTOR)));

        runner.run();

        verify(repository, times(1)).save(any());
        verify(repository).save(antigua);
        assertEquals(HASH_CLIENTE, antigua.getClaveHash());
    }

    @Test
    void credencialesYaCifradas_noSeModifican() throws Exception {
        Autenticacion cliente = credencial("cliente@pagoflex.cl", DatosIniciales.sha256("OtraClave#1"));
        when(repository.findByCorreo("cliente@pagoflex.cl")).thenReturn(Optional.of(cliente));
        when(repository.findByCorreo("gestor@pagoflex.cl"))
                .thenReturn(Optional.of(credencial("gestor@pagoflex.cl", HASH_GESTOR)));

        runner.run();

        verify(repository, never()).save(any());
        assertEquals(DatosIniciales.sha256("OtraClave#1"), cliente.getClaveHash());
    }

    private Autenticacion credencial(String correo, String claveHash) {
        Autenticacion cred = new Autenticacion();
        cred.setCorreo(correo);
        cred.setClaveHash(claveHash);
        return cred;
    }
}
