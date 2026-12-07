package com.PagoFlex.Incidencias.Controller;

import com.PagoFlex.Incidencias.Client.UsuarioFeignClient;
import com.PagoFlex.Incidencias.Model.Incidencia;
import com.PagoFlex.Incidencias.Service.IncidenciaService;
import com.PagoFlex.Incidencias.Service.PermisoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Usa el PermisoService real con ms-usuarios simulado, para probar la matriz de permisos completa.
 * Usuarios: 10 cliente dueño, 11 otro cliente, 2 agente, 3 ejecutivo.
 */
@ExtendWith(MockitoExtension.class)
class IncidenciaControllerTest {

    private static final Map<String, String> ACCESO_DENEGADO = Map.of("error", "Acceso denegado");
    private static final Long CLIENTE = 10L;
    private static final Long OTRO_CLIENTE = 11L;
    private static final Long AGENTE = 2L;
    private static final Long EJECUTIVO = 3L;

    @Mock
    private IncidenciaService service;

    @Mock
    private UsuarioFeignClient usuarioFeignClient;

    private IncidenciaController controller;

    private Incidencia incidencia;

    @BeforeEach
    void setUp() {
        controller = new IncidenciaController(service, new PermisoService(usuarioFeignClient));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(CLIENTE, CLIENTE)).thenReturn(Map.of("rol", "CLIENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(OTRO_CLIENTE, OTRO_CLIENTE)).thenReturn(Map.of("rol", "CLIENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(AGENTE, AGENTE)).thenReturn(Map.of("rol", "AGENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(EJECUTIVO, EJECUTIVO)).thenReturn(Map.of("rol", "EJECUTIVO"));

        incidencia = new Incidencia();
        incidencia.setId(1L);
        incidencia.setUsuarioId(CLIENTE);
        incidencia.setTitulo("Error en pago");
        incidencia.setDescripcion("No se reflejó la transferencia");
    }

    private void assertProhibido(ResponseEntity<?> respuesta) {
        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
    }

    @Test
    void listarTodas_comoAgenteOEjecutivo_retornaOk() {
        when(service.listarTodas()).thenReturn(List.of(incidencia));

        assertEquals(List.of(incidencia), controller.listarTodas(AGENTE).getBody());
        assertEquals(HttpStatus.OK, controller.listarTodas(EJECUTIVO).getStatusCode());
    }

    @Test
    void listarTodas_comoClienteOSinHeader_retornaForbidden() {
        assertProhibido(controller.listarTodas(CLIENTE));
        assertProhibido(controller.listarTodas(null));
        verify(service, never()).listarTodas();
    }

    @Test
    void listarPorUsuario_propio_retornaOk() {
        when(service.listarPorUsuario(CLIENTE)).thenReturn(List.of(incidencia));

        assertEquals(List.of(incidencia), controller.listarPorUsuario(CLIENTE, CLIENTE).getBody());
    }

    @Test
    void listarPorUsuario_deOtroCliente_retornaForbidden() {
        assertProhibido(controller.listarPorUsuario(CLIENTE, OTRO_CLIENTE));
        verify(service, never()).listarPorUsuario(anyLong());
    }

    @Test
    void obtenerPorId_duenoOPersonal_retornaOk() {
        when(service.obtenerPorId(1L)).thenReturn(incidencia);

        assertEquals(incidencia, controller.obtenerPorId(1L, CLIENTE).getBody());
        assertEquals(HttpStatus.OK, controller.obtenerPorId(1L, EJECUTIVO).getStatusCode());
    }

    @Test
    void obtenerPorId_deOtroCliente_retornaForbidden() {
        when(service.obtenerPorId(1L)).thenReturn(incidencia);

        assertProhibido(controller.obtenerPorId(1L, OTRO_CLIENTE));
    }

    @Test
    void obtenerPorId_noExiste_retornaNotFound() {
        when(service.obtenerPorId(99L)).thenThrow(new RuntimeException("Incidencia no encontrada"));

        assertEquals(HttpStatus.NOT_FOUND, controller.obtenerPorId(99L, AGENTE).getStatusCode());
    }

    @Test
    void crear_clienteParaSiMismo_retornaCreated() {
        when(service.crearIncidencia(any(Incidencia.class), eq(CLIENTE))).thenReturn(incidencia);

        ResponseEntity<?> respuesta = controller.crear(incidencia, CLIENTE);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertEquals(incidencia, respuesta.getBody());
    }

    @Test
    void crear_paraOtroUsuarioOComoPersonal_retornaForbiddenSinCrear() {
        assertProhibido(controller.crear(incidencia, OTRO_CLIENTE));
        assertProhibido(controller.crear(incidencia, AGENTE));
        assertProhibido(controller.crear(incidencia, null));
        verify(service, never()).crearIncidencia(any(), any());
    }

    @Test
    void crear_usuarioInvalido_retornaBadRequestConError() {
        when(service.crearIncidencia(any(Incidencia.class), eq(CLIENTE)))
                .thenThrow(new IllegalArgumentException("El usuario no existe"));

        ResponseEntity<?> respuesta = controller.crear(incidencia, CLIENTE);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals(Map.of("error", "El usuario no existe"), respuesta.getBody());
    }

    @Test
    void actualizarEstado_comoAgente_retornaOk() {
        when(service.actualizarEstado(1L, "RESUELTA", "Listo")).thenReturn(incidencia);

        ResponseEntity<?> respuesta = controller.actualizarEstado(1L, Map.of("estado", "RESUELTA", "respuestaSoporte", "Listo"), AGENTE);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(incidencia, respuesta.getBody());
    }

    @Test
    void actualizarEstado_comoEjecutivoOCliente_retornaForbiddenSinCambiar() {
        assertProhibido(controller.actualizarEstado(1L, Map.of("estado", "RESUELTA"), EJECUTIVO));
        assertProhibido(controller.actualizarEstado(1L, Map.of("estado", "RESUELTA"), CLIENTE));
        verify(service, never()).actualizarEstado(anyLong(), anyString(), any());
    }

    @Test
    void actualizarEstado_noExiste_retornaNotFound() {
        when(service.actualizarEstado(eq(99L), anyString(), any())).thenThrow(new RuntimeException("Incidencia no encontrada"));

        assertEquals(HttpStatus.NOT_FOUND, controller.actualizarEstado(99L, Map.of("estado", "RESUELTA"), AGENTE).getStatusCode());
    }

    @Test
    void eliminar_comoAgente_retornaNoContent() {
        assertEquals(HttpStatus.NO_CONTENT, controller.eliminar(1L, AGENTE).getStatusCode());
        verify(service).eliminarIncidencia(1L);
    }

    @Test
    void eliminar_comoEjecutivo_retornaForbiddenSinEliminar() {
        assertProhibido(controller.eliminar(1L, EJECUTIVO));
        verify(service, never()).eliminarIncidencia(anyLong());
    }

    @Test
    void eliminar_noExiste_retornaNotFound() {
        doThrow(new RuntimeException("Incidencia no encontrada")).when(service).eliminarIncidencia(99L);

        assertEquals(HttpStatus.NOT_FOUND, controller.eliminar(99L, AGENTE).getStatusCode());
    }
}
