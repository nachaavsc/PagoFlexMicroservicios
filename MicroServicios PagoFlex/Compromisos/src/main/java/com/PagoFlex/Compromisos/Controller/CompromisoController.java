package com.PagoFlex.Compromisos.Controller;

import com.PagoFlex.Compromisos.Exception.AccesoDenegadoException;
import com.PagoFlex.Compromisos.Model.Compromiso;
import com.PagoFlex.Compromisos.Model.Pago;
import com.PagoFlex.Compromisos.Service.CompromisoService;
import com.PagoFlex.Compromisos.Service.PermisoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/compromisos")
@RequiredArgsConstructor
@Tag(name = "Compromisos", description = "Gestión de compromisos de pago y abonos")
public class CompromisoController {

    static final String HEADER_USUARIO = "X-Usuario-Id";

    private final CompromisoService compromisoService;
    private final PermisoService permisoService;

    @GetMapping
    @Operation(summary = "Listar todos los compromisos (agente o ejecutivo)")
    public ResponseEntity<?> listarTodos(@RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPersonal(solicitanteId);
            return ResponseEntity.ok(compromisoService.listarTodos());
        } catch (AccesoDenegadoException e) {
            return prohibido();
        }
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar compromisos de un usuario (el mismo cliente, agente o ejecutivo)")
    public ResponseEntity<?> listarPorUsuario(@PathVariable Long usuarioId,
                                              @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPropioOPersonal(solicitanteId, usuarioId);
            return ResponseEntity.ok(compromisoService.listarPorUsuario(usuarioId));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de un compromiso (dueño, agente o ejecutivo)")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id,
                                          @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            Compromiso compromiso = compromisoService.obtenerPorId(id);
            permisoService.exigirPropioOPersonal(solicitanteId, compromiso.getUsuarioId());
            return ResponseEntity.ok(compromiso);
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    @Operation(summary = "Crear compromiso (solo agente), validando el cliente vía Feign")
    public ResponseEntity<?> crear(@Valid @RequestBody Compromiso compromiso,
                                   @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirAgente(solicitanteId);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(compromisoService.crearCompromiso(compromiso, solicitanteId));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/pagos")
    @Operation(summary = "Registrar un pago (solo el cliente dueño del compromiso)")
    public ResponseEntity<?> registrarPago(@PathVariable Long id, @RequestBody Pago pago,
                                           @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            Compromiso compromiso = compromisoService.obtenerPorId(id);
            permisoService.exigirClienteDueno(solicitanteId, compromiso.getUsuarioId());
            return ResponseEntity.status(HttpStatus.CREATED).body(compromisoService.registrarPago(id, pago));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/pagos")
    @Operation(summary = "Listar pagos de un compromiso (dueño, agente o ejecutivo)")
    public ResponseEntity<?> listarPagos(@PathVariable Long id,
                                         @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            Compromiso compromiso = compromisoService.obtenerPorId(id);
            permisoService.exigirPropioOPersonal(solicitanteId, compromiso.getUsuarioId());
            return ResponseEntity.ok(compromisoService.listarPagosPorCompromiso(id));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un compromiso (solo agente)")
    public ResponseEntity<?> eliminar(@PathVariable Long id,
                                      @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirAgente(solicitanteId);
            compromisoService.eliminarCompromiso(id);
            return ResponseEntity.noContent().build();
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private ResponseEntity<Map<String, String>> prohibido() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Acceso denegado"));
    }
}
