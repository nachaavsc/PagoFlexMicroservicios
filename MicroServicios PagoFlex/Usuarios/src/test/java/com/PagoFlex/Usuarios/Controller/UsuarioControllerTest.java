package com.PagoFlex.Usuarios.Controller;

import com.PagoFlex.Usuarios.Exception.AccesoDenegadoException;
import com.PagoFlex.Usuarios.Model.Usuario;
import com.PagoFlex.Usuarios.Service.PermisoService;
import com.PagoFlex.Usuarios.Service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    private static final Map<String, String> ACCESO_DENEGADO = Map.of("error", "Acceso denegado");

    @Mock
    private UsuarioService service;

    @Mock
    private PermisoService permisoService;

    @InjectMocks
    private UsuarioController controller;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNombre("Ana");
        usuario.setCorreo("ana@pagoflex.cl");
    }

    @Test
    void listarTodos_comoPersonal_retornaOk() {
        when(service.listarTodos()).thenReturn(List.of(usuario));

        ResponseEntity<?> respuesta = controller.listarTodos(2L);

        verify(permisoService).exigirPersonal(2L);
        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(List.of(usuario), respuesta.getBody());
    }

    @Test
    void listarTodos_comoCliente_retornaForbiddenSinListar() {
        doThrow(new AccesoDenegadoException()).when(permisoService).exigirPersonal(1L);

        ResponseEntity<?> respuesta = controller.listarTodos(1L);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
        verify(service, never()).listarTodos();
    }

    @Test
    void obtenerPorId_existente_retornaOk() {
        when(service.obtenerPorId(1L)).thenReturn(usuario);

        ResponseEntity<?> respuesta = controller.obtenerPorId(1L, 1L);

        verify(permisoService).exigirPropioOPersonal(1L, 1L);
        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(usuario, respuesta.getBody());
    }

    @Test
    void obtenerPorId_deOtroClienteOSinHeader_retornaForbidden() {
        doThrow(new AccesoDenegadoException()).when(permisoService).exigirPropioOPersonal(any(), eq(5L));

        ResponseEntity<?> respuesta = controller.obtenerPorId(5L, 1L);
        ResponseEntity<?> sinHeader = controller.obtenerPorId(5L, null);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
        assertEquals(HttpStatus.FORBIDDEN, sinHeader.getStatusCode());
        verify(service, never()).obtenerPorId(anyLong());
    }

    @Test
    void obtenerPorId_noExiste_retornaNotFound() {
        when(service.obtenerPorId(99L)).thenThrow(new RuntimeException("Usuario no encontrado"));

        assertEquals(HttpStatus.NOT_FOUND, controller.obtenerPorId(99L, 2L).getStatusCode());
    }

    @Test
    void obtenerPorCorreo_propio_retornaOk() {
        when(service.obtenerPorCorreo("ana@pagoflex.cl")).thenReturn(usuario);

        ResponseEntity<?> respuesta = controller.obtenerPorCorreo("ana@pagoflex.cl", 1L);

        verify(permisoService).exigirPropioOPersonal(1L, 1L);
        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(usuario, respuesta.getBody());
    }

    @Test
    void obtenerPorCorreo_sinHeader_retornaForbiddenSinBuscar() {
        when(permisoService.rolDe(null)).thenThrow(new AccesoDenegadoException());

        ResponseEntity<?> respuesta = controller.obtenerPorCorreo("ana@pagoflex.cl", null);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
        verify(service, never()).obtenerPorCorreo(any());
    }

    @Test
    void obtenerPorCorreo_deOtroCliente_retornaForbidden() {
        when(service.obtenerPorCorreo("ana@pagoflex.cl")).thenReturn(usuario);
        doThrow(new AccesoDenegadoException()).when(permisoService).exigirPropioOPersonal(5L, 1L);

        ResponseEntity<?> respuesta = controller.obtenerPorCorreo("ana@pagoflex.cl", 5L);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
    }

    @Test
    void obtenerPorCorreo_noExiste_retornaNotFound() {
        when(service.obtenerPorCorreo("no@pagoflex.cl")).thenThrow(new RuntimeException("Usuario no encontrado"));

        assertEquals(HttpStatus.NOT_FOUND, controller.obtenerPorCorreo("no@pagoflex.cl", 2L).getStatusCode());
    }

    @Test
    void verificarTelefono_respondeSoloSiCoincideSinDatosDelUsuario() {
        when(service.telefonoCoincide("ana@pagoflex.cl", "912345678")).thenReturn(true);
        when(service.telefonoCoincide("ana@pagoflex.cl", "900000000")).thenReturn(false);

        ResponseEntity<Map<String, Boolean>> ok = controller.verificarTelefono(Map.of("correo", "ana@pagoflex.cl", "telefono", "912345678"));
        ResponseEntity<Map<String, Boolean>> distinto = controller.verificarTelefono(Map.of("correo", "ana@pagoflex.cl", "telefono", "900000000"));

        assertEquals(HttpStatus.OK, ok.getStatusCode());
        assertEquals(Map.of("coincide", true), ok.getBody());
        assertEquals(Map.of("coincide", false), distinto.getBody());
    }

    @Test
    void crear_valido_retornaCreated() {
        when(service.crearUsuario(any(Usuario.class))).thenReturn(usuario);

        ResponseEntity<?> respuesta = controller.crear(usuario);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertEquals(usuario, respuesta.getBody());
    }

    @Test
    void crear_correoDuplicado_retornaBadRequestConError() {
        when(service.crearUsuario(any(Usuario.class))).thenThrow(new IllegalArgumentException("El correo ya está registrado"));

        ResponseEntity<?> respuesta = controller.crear(usuario);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals(Map.of("error", "El correo ya está registrado"), respuesta.getBody());
    }

    @Test
    void actualizar_propioPerfil_noPuedeCambiarRol() {
        when(permisoService.rolDe(1L)).thenReturn("CLIENTE");
        when(service.actualizarUsuario(eq(1L), any(Usuario.class), eq(false))).thenReturn(usuario);

        ResponseEntity<?> respuesta = controller.actualizar(1L, usuario, 1L);

        verify(permisoService).exigirPropioOEjecutivo(1L, 1L);
        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(usuario, respuesta.getBody());
    }

    @Test
    void actualizar_comoEjecutivo_puedeCambiarRol() {
        when(permisoService.rolDe(3L)).thenReturn("EJECUTIVO");
        when(service.actualizarUsuario(eq(1L), any(Usuario.class), eq(true))).thenReturn(usuario);

        ResponseEntity<?> respuesta = controller.actualizar(1L, usuario, 3L);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        verify(service).actualizarUsuario(1L, usuario, true);
    }

    @Test
    void actualizar_perfilAjenoSinSerEjecutivo_retornaForbiddenSinGuardar() {
        doThrow(new AccesoDenegadoException()).when(permisoService).exigirPropioOEjecutivo(2L, 1L);

        ResponseEntity<?> respuesta = controller.actualizar(1L, usuario, 2L);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
        verify(service, never()).actualizarUsuario(anyLong(), any(), anyBoolean());
    }

    @Test
    void actualizar_noExiste_retornaNotFound() {
        when(permisoService.rolDe(3L)).thenReturn("EJECUTIVO");
        when(service.actualizarUsuario(eq(99L), any(Usuario.class), eq(true)))
                .thenThrow(new RuntimeException("Usuario no encontrado"));

        assertEquals(HttpStatus.NOT_FOUND, controller.actualizar(99L, usuario, 3L).getStatusCode());
    }

    @Test
    void eliminar_comoEjecutivo_retornaNoContent() {
        assertEquals(HttpStatus.NO_CONTENT, controller.eliminar(1L, 3L).getStatusCode());
        verify(permisoService).exigirEjecutivo(3L);
        verify(service).eliminarUsuario(1L);
    }

    @Test
    void eliminar_comoAgente_retornaForbiddenSinEliminar() {
        doThrow(new AccesoDenegadoException()).when(permisoService).exigirEjecutivo(2L);

        ResponseEntity<?> respuesta = controller.eliminar(1L, 2L);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        assertEquals(ACCESO_DENEGADO, respuesta.getBody());
        verify(service, never()).eliminarUsuario(anyLong());
    }

    @Test
    void eliminar_noExiste_retornaNotFound() {
        doThrow(new RuntimeException("Usuario no encontrado")).when(service).eliminarUsuario(99L);

        assertEquals(HttpStatus.NOT_FOUND, controller.eliminar(99L, 3L).getStatusCode());
    }
}
