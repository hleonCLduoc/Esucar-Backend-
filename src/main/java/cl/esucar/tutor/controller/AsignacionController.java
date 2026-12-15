package cl.esucar.tutor.controller;

import cl.esucar.tutor.dto.AsignacionRequest;
import cl.esucar.tutor.dto.AsignacionResponse;
import cl.esucar.tutor.service.AsignacionService;
import cl.esucar.tutor.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/asignaciones")
@org.springframework.transaction.annotation.Transactional
public class AsignacionController {
    @org.springframework.beans.factory.annotation.Autowired
    private cl.esucar.tutor.service.AcademicoService academico;

    private final AuthService authService;
    private final AsignacionService asignacionService;

    public AsignacionController(AuthService authService, AsignacionService asignacionService) {
        this.authService = authService;
        this.asignacionService = asignacionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AsignacionResponse aceptar(
            @RequestHeader(value = "Authorization", required = false) String autorizacion,
            @Valid @RequestBody AsignacionRequest solicitud) {
        var resultado = asignacionService.aceptar(authService.obtenerUsuario(autorizacion), solicitud);
        // La asignación principal debe responder aunque falle la generación de avisos
        // o la selección automática del ayudante.
        return resultado;
    }

    @GetMapping("/mi-profesor")
    public AsignacionResponse consultar(
            @RequestHeader(value = "Authorization", required = false) String autorizacion) {
        return asignacionService.consultar(authService.obtenerUsuario(autorizacion));
    }
}
