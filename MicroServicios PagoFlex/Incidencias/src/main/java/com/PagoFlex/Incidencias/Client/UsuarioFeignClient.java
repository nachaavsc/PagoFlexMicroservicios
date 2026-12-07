package com.PagoFlex.Incidencias.Client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import java.util.Map;

@FeignClient(name = "ms-usuarios")
public interface UsuarioFeignClient {
    // ms-usuarios exige saber quién consulta, así que se reenvía el mismo header que mandó la app
    @GetMapping("/api/usuarios/{id}")
    Map<String, Object> obtenerUsuarioPorId(@PathVariable("id") Long id,
                                            @RequestHeader("X-Usuario-Id") Long solicitanteId);
}
