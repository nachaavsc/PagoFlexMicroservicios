package com.PagoFlex.Usuarios.Controller;

import com.PagoFlex.Usuarios.Exception.AccesoDenegadoException;
import com.PagoFlex.Usuarios.Model.Usuario;
import com.PagoFlex.Usuarios.Service.PermisoService;
import com.PagoFlex.Usuarios.Service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Gestión de perfiles de usuario")
public class UsuarioController {

    static final String HEADER_USUARIO = "X-Usuario-Id";

    private final UsuarioService usuarioService;
    private final PermisoService permisoService;

    @GetMapping
    @Operation(summary = "Listar todos los usuarios (agente o ejecutivo)")
    public ResponseEntity<?> listarTodos(@RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPersonal(solicitanteId);
            return ResponseEntity.ok(usuarioService.listarTodos());
        } catch (AccesoDenegadoException e) {
            return prohibido();
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener perfil de usuario por ID (el mismo usuario, agente o ejecutivo)")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id,
                                          @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPropioOPersonal(solicitanteId, id);
            return ResponseEntity.ok(usuarioService.obtenerPorId(id));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/correo/{correo}")
    @Operation(summary = "Buscar perfil por correo (el mismo usuario, agente o ejecutivo)")
    public ResponseEntity<?> obtenerPorCorreo(@PathVariable String correo,
                                              @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            // Se revisa el rol antes de buscar, para no revelar qué correos existen
            permisoService.rolDe(solicitanteId);
            Usuario usuario = usuarioService.obtenerPorCorreo(correo);
            permisoService.exigirPropioOPersonal(solicitanteId, usuario.getId());
            return ResponseEntity.ok(usuario);
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/verificar-telefono")
    @Operation(summary = "Verificar que el teléfono corresponde al correo (para recuperar la clave)")
    public ResponseEntity<Map<String, Boolean>> verificarTelefono(@RequestBody Map<String, String> body) {
        // Solo responde si coincide; nunca devuelve el teléfono guardado
        return ResponseEntity.ok(Map.of("coincide",
                usuarioService.telefonoCoincide(body.get("correo"), body.get("telefono"))));
    }

    @PostMapping
    @Operation(summary = "Crear perfil de usuario (siempre con rol CLIENTE)")
    public ResponseEntity<?> crear(@RequestBody Usuario usuario) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crearUsuario(usuario));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar perfil (el mismo usuario o un ejecutivo; solo el ejecutivo cambia roles)")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Usuario datos,
                                        @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirPropioOEjecutivo(solicitanteId, id);
            boolean puedeCambiarRol = PermisoService.EJECUTIVO.equals(permisoService.rolDe(solicitanteId));
            return ResponseEntity.ok(usuarioService.actualizarUsuario(id, datos, puedeCambiarRol));
        } catch (AccesoDenegadoException e) {
            return prohibido();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar perfil de usuario (solo ejecutivo)")
    public ResponseEntity<?> eliminar(@PathVariable Long id,
                                      @RequestHeader(value = HEADER_USUARIO, required = false) Long solicitanteId) {
        try {
            permisoService.exigirEjecutivo(solicitanteId);
            usuarioService.eliminarUsuario(id);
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
