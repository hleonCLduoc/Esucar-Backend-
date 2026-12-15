package cl.esucar.tutor.controller;

import cl.esucar.tutor.dto.PerfilProfesorRequest;
import cl.esucar.tutor.dto.UsuarioResponse;
import cl.esucar.tutor.model.Profesor;
import cl.esucar.tutor.model.Rol;
import cl.esucar.tutor.service.AuthService;
import cl.esucar.tutor.service.ProfesorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequestMapping("/api/profesores")
public class PerfilProfesorController{
        private final AuthService authService;
        private final ProfesorService profesorService;

        public PerfilProfesorController(
                AuthService authService,
                ProfesorService profesorService
        )
        {
            this.authService = authService;
            this.profesorService = profesorService;
        }

        @PutMapping("/mi-perfil")
        public Profesor guardarMiPerfil(
                @RequestHeader(
                        value = "Authorization",
                        required = false
                ) String autorizacion,
                @Valid @RequestBody PerfilProfesorRequest perfil
        ){
            UsuarioResponse usuario = authService.obtenerUsuario(
                    autorizacion
            );
            if (!usuario.getRol().esDocente()){
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Solo los profesores pueden configurar este perfil"
                );
            }
            return profesorService.guardarPerfil(usuario, perfil);
        }



}
