package com.PagoFlex.Incidencias.Controller;

import com.PagoFlex.Incidencias.Exception.AccesoDenegadoException;
import com.PagoFlex.Incidencias.Model.Incidencia;
import com.PagoFlex.Incidencias.Service.IncidenciaService;
import com.PagoFlex.Incidencias.Service.PermisoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/incidencias")
@RequiredArgsConstructor
@Tag(name = "Incidencias", description = "Reporte y seguimiento de incidencias")
public class IncidenciaController {

    static final String HEADER_USUARIO = "X-Usuario-Id";

    private final IncidenciaService incidenciaService;
    private final PermisoService permisoService;

    @GetMapping
    @Operation(summary = "Listar todas las incidencias (agente o ejecutivo)")
    public ResponseEntity<?> listarTodas(@RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPersonal(solicitanteId);
            return ResponseEntity.ok(incidenciaService.listarTodas());
        } catch (AccesoDenegadoException e) {
            return prohibido();
        }
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar incidencias de un usuario (el mismo cliente, agente o ejecutivo)")
    public ResponseEntity<?> listarPorUsuario(@PathVariable Long usuarioId,
                                              @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPropioOPersonal(solicitanteId, usuarioId);
            return ResponseEntity.ok(incidenciaService.listarPorUsuario(usuarioId));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de una incidencia (dueño, agente o ejecutivo)")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id,
                                          @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            Incidencia incidencia = incidenciaService.obtenerPorId(id);
            permisoService.exigirPropioOPersonal(solicitanteId, incidencia.getUsuarioId());
            return ResponseEntity.ok(incidencia);
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    @Operation(summary = "Reportar incidencia (solo el cliente, para sí mismo)")
    public ResponseEntity<?> crear(@Valid @RequestBody Incidencia incidencia,
                                   @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirClienteDueno(solicitanteId, incidencia.getUsuarioId());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(incidenciaService.crearIncidencia(incidencia, solicitanteId));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualizar estado y respuesta de soporte (solo agente)")
    public ResponseEntity<?> actualizarEstado(@PathVariable Long id, @RequestBody Map<String, String> body,
                                              @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirAgente(solicitanteId);
            return ResponseEntity.ok(incidenciaService.actualizarEstado(
                    id,
                    body.get("estado"),
                    body.get("respuestaSoporte")
            ));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar incidencia (solo agente)")
    public ResponseEntity<?> eliminar(@PathVariable Long id,
                                      @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirAgente(solicitanteId);
            incidenciaService.eliminarIncidencia(id);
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
