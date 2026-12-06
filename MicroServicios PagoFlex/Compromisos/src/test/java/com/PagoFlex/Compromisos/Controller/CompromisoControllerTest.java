package com.PagoFlex.Compromisos.Controller;

import com.PagoFlex.Compromisos.Client.UsuarioFeignClient;
import com.PagoFlex.Compromisos.Model.Compromiso;
import com.PagoFlex.Compromisos.Model.Pago;
import com.PagoFlex.Compromisos.Service.CompromisoService;
import com.PagoFlex.Compromisos.Service.PermisoService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Usa el PermisoService real con ms-usuarios simulado, para probar la matriz de permisos completa.
 * Usuarios: 10 cliente dueño, 11 otro cliente, 2 agente, 3 ejecutivo.
 */
@ExtendWith(MockitoExtension.class)
class CompromisoControllerTest {

    private static final Map<String, String> ACCESO_DENEGADO = Map.of("error", "Acceso denegado");
    private static final Long CLIENTE = 10L;
    private static final Long OTRO_CLIENTE = 11L;
    private static final Long AGENTE = 2L;
    private static final Long EJECUTIVO = 3L;

    @Mock
    private CompromisoService service;

    @Mock
    private UsuarioFeignClient usuarioFeignClient;

    private CompromisoController controller;

    private Compromiso compromiso;

    private Pago pago;

    @BeforeEach
    void setUp() {
        controller = new CompromisoController(service, new PermisoService(usuarioFeignClient));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(CLIENTE, CLIENTE)).thenReturn(Map.of("rol", "CLIENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(OTRO_CLIENTE, OTRO_CLIENTE)).thenReturn(Map.of("rol", "CLIENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(AGENTE, AGENTE)).thenReturn(Map.of("rol", "AGENTE"));
        lenient().when(usuarioFeignClient.obtenerUsuarioPorId(EJECUTIVO, EJECUTIVO)).thenReturn(Map.of("rol", "EJECUTIVO"));

        compromiso = new Compromiso();
        compromiso.setId(1L);
        compromiso.setUsuarioId(CLIENTE);
        compromiso.setTitulo("Arriendo");
        compromiso.setMontoTotal(1000.0);

        pago = new Pago();
        pago.setMonto(400.0);
    }

    private void assertProhibido(ResponseEntity<?> respuesta) {
        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
    }

    @Test
    void listarTodos_comoAgenteOEjecutivo_retornaOk() {
        when(service.listarTodos()).thenReturn(List.of(compromiso));

        assertEquals(List.of(compromiso), controller.listarTodos(AGENTE).getBody());
        assertEquals(HttpStatus.OK, controller.listarTodos(EJECUTIVO).getStatusCode());
    }

    @Test
    void listarTodos_comoClienteOSinHeader_retornaForbidden() {
        assertProhibido(controller.listarTodos(CLIENTE));
        assertProhibido(controller.listarTodos(null));
        verify(service, never()).listarTodos();
    }

    @Test
    void listarTodos_usuarioInexistenteEnMsUsuarios_retornaForbidden() {
        when(usuarioFeignClient.obtenerUsuarioPorId(99L, 99L)).thenThrow(new RuntimeException("404"));

        assertProhibido(controller.listarTodos(99L));
        verify(service, never()).listarTodos();
    }

    @Test
    void listarPorUsuario_propioYPersonal_retornaOk() {
        when(service.listarPorUsuario(CLIENTE)).thenReturn(List.of(compromiso));

        assertEquals(HttpStatus.OK, controller.listarPorUsuario(CLIENTE, CLIENTE).getStatusCode());
        assertEquals(HttpStatus.OK, controller.listarPorUsuario(CLIENTE, EJECUTIVO).getStatusCode());
    }

    @Test
    void listarPorUsuario_deOtroCliente_retornaForbidden() {
        assertProhibido(controller.listarPorUsuario(CLIENTE, OTRO_CLIENTE));
        verify(service, never()).listarPorUsuario(anyLong());
    }

    @Test
    void obtenerPorId_dueno_retornaOk() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);

        ResponseEntity<?> respuesta = controller.obtenerPorId(1L, CLIENTE);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(compromiso, respuesta.getBody());
    }

    @Test
    void obtenerPorId_deOtroCliente_retornaForbidden() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);

        assertProhibido(controller.obtenerPorId(1L, OTRO_CLIENTE));
    }

    @Test
    void obtenerPorId_noExiste_retornaNotFound() {
        when(service.obtenerPorId(99L)).thenThrow(new RuntimeException("Compromiso no encontrado"));

        assertEquals(HttpStatus.NOT_FOUND, controller.obtenerPorId(99L, AGENTE).getStatusCode());
    }

    @Test
    void crear_comoAgente_retornaCreated() {
        when(service.crearCompromiso(any(Compromiso.class), eq(AGENTE))).thenReturn(compromiso);

        ResponseEntity<?> respuesta = controller.crear(compromiso, AGENTE);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertEquals(compromiso, respuesta.getBody());
    }

    @Test
    void crear_comoEjecutivoOCliente_retornaForbiddenSinCrear() {
        assertProhibido(controller.crear(compromiso, EJECUTIVO));
        assertProhibido(controller.crear(compromiso, CLIENTE));
        verify(service, never()).crearCompromiso(any(), any());
    }

    @Test
    void crear_usuarioInvalido_retornaBadRequestConError() {
        when(service.crearCompromiso(any(Compromiso.class), eq(AGENTE)))
                .thenThrow(new IllegalArgumentException("El usuario no existe"));

        ResponseEntity<?> respuesta = controller.crear(compromiso, AGENTE);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals(Map.of("error", "El usuario no existe"), respuesta.getBody());
    }

    @Test
    void registrarPago_clienteDueno_retornaCreated() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);
        when(service.registrarPago(1L, pago)).thenReturn(pago);

        ResponseEntity<?> respuesta = controller.registrarPago(1L, pago, CLIENTE);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertEquals(pago, respuesta.getBody());
    }

    @Test
    void registrarPago_otroClienteOPersonal_retornaForbiddenSinPagar() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);

        assertProhibido(controller.registrarPago(1L, pago, OTRO_CLIENTE));
        assertProhibido(controller.registrarPago(1L, pago, AGENTE));
        assertProhibido(controller.registrarPago(1L, pago, EJECUTIVO));
        verify(service, never()).registrarPago(anyLong(), any());
    }

    @Test
    void registrarPago_montoInvalido_retornaBadRequestConError() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);
        when(service.registrarPago(1L, pago)).thenThrow(new IllegalArgumentException("El monto del pago debe ser mayor a cero"));

        ResponseEntity<?> respuesta = controller.registrarPago(1L, pago, CLIENTE);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals(Map.of("error", "El monto del pago debe ser mayor a cero"), respuesta.getBody());
    }

    @Test
    void registrarPago_compromisoNoExiste_retornaNotFound() {
        when(service.obtenerPorId(99L)).thenThrow(new RuntimeException("Compromiso no encontrado"));

        assertEquals(HttpStatus.NOT_FOUND, controller.registrarPago(99L, pago, CLIENTE).getStatusCode());
    }

    @Test
    void listarPagos_duenoYPersonal_retornaOk() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);
        when(service.listarPagosPorCompromiso(1L)).thenReturn(List.of(pago));

        assertEquals(List.of(pago), controller.listarPagos(1L, CLIENTE).getBody());
        assertEquals(HttpStatus.OK, controller.listarPagos(1L, EJECUTIVO).getStatusCode());
    }

    @Test
    void listarPagos_deOtroCliente_retornaForbidden() {
        when(service.obtenerPorId(1L)).thenReturn(compromiso);

        assertProhibido(controller.listarPagos(1L, OTRO_CLIENTE));
        verify(service, never()).listarPagosPorCompromiso(anyLong());
    }

    @Test
    void eliminar_comoAgente_retornaNoContent() {
        assertEquals(HttpStatus.NO_CONTENT, controller.eliminar(1L, AGENTE).getStatusCode());
        verify(service).eliminarCompromiso(1L);
    }

    @Test
    void eliminar_comoEjecutivo_retornaForbiddenSinEliminar() {
        assertProhibido(controller.eliminar(1L, EJECUTIVO));
        verify(service, never()).eliminarCompromiso(anyLong());
    }

    @Test
    void eliminar_noExiste_retornaNotFound() {
        doThrow(new RuntimeException("Compromiso no encontrado")).when(service).eliminarCompromiso(99L);

        assertEquals(HttpStatus.NOT_FOUND, controller.eliminar(99L, AGENTE).getStatusCode());
    }
}
