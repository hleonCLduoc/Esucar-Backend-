package cl.esucar.tutor.service;

import cl.esucar.tutor.dto.*;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AsignacionServiceTests {
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PerfilProfesorRepository profesores = mock(PerfilProfesorRepository.class);
    private final AsignacionRepository asignaciones = mock(AsignacionRepository.class);
    private final ProfesorService temas = new ProfesorService(profesores, usuarios);
    private final AsignacionService servicio = new AsignacionService(
            usuarios, profesores, asignaciones, temas);
    private final UsuarioResponse sesion = new UsuarioResponse(
            1L, "Alumno", "alumno@alumno.esucar.cl", Rol.ESTUDIANTE);

    @Test
    void aceptaSinConsumirCupos() {
        var profesor = preparar(1);
        when(asignaciones.save(any(Asignacion.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        var respuesta = servicio.aceptar(sesion, solicitud());

        assertEquals(1L, respuesta.alumnoId());
        assertEquals(2L, respuesta.profesorId());
        assertEquals(1, profesor.comoRespuesta().getCuposDisponibles());
        verify(asignaciones).save(any(Asignacion.class));
    }

    @Test
    void rechazaAsignacionDuplicadaSinDescontarCupos() {
        var profesor = preparar(3);
        when(asignaciones.existsById(1L)).thenReturn(true);

        var error = assertThrows(ResponseStatusException.class,
                () -> servicio.aceptar(sesion, solicitud()));

        assertEquals(409, error.getStatusCode().value());
        assertEquals(3, profesor.comoRespuesta().getCuposDisponibles());
        verify(asignaciones, never()).save(any());
    }

    @Test
    void permiteAsignarSinLimiteDeCupos() {
        preparar(0);
        when(asignaciones.save(any(Asignacion.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(2L, servicio.aceptar(sesion, solicitud()).profesorId());
        verify(asignaciones).save(any(Asignacion.class));
    }

    @Test
    void rechazaCuentaDeProfesorAunqueLaSesionDigaEstudiante() {
        Usuario profesor = cuenta(1L, Rol.PROFESOR);
        when(usuarios.buscarParaActualizar(1L))
                .thenReturn(Optional.of(profesor));
        var error = assertThrows(ResponseStatusException.class,
                () -> servicio.aceptar(sesion, solicitud()));
        assertEquals(403, error.getStatusCode().value());
        verify(asignaciones, never()).save(any());
    }

    @Test
    void rechazaTemaNoPermitidoSinDescontar() {
        var profesor = preparar(2);
        var solicitud = solicitud();
        solicitud.setTema("Otro tema");
        var error = assertThrows(ResponseStatusException.class,
                () -> servicio.aceptar(sesion, solicitud));
        assertEquals(400, error.getStatusCode().value());
        assertEquals(2, profesor.comoRespuesta().getCuposDisponibles());
        verify(asignaciones, never()).save(any());
    }

    private PerfilProfesor preparar(int cupos) {
        Usuario alumno = cuenta(1L, Rol.ESTUDIANTE);
        when(usuarios.buscarParaActualizar(1L))
                .thenReturn(Optional.of(alumno));
        var profesor = new PerfilProfesor(cuenta(2L, Rol.PROFESOR),
                "Violencia intrafamiliar", "Seguridad comunitaria", "Investigación policial", cupos);
        when(profesores.buscarParaActualizar(2L)).thenReturn(Optional.of(profesor));
        return profesor;
    }

    private Usuario cuenta(Long id, Rol rol) {
        var usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        when(usuario.getRol()).thenReturn(rol);
        when(usuario.getNombre()).thenReturn("Prueba");
        return usuario;
    }

    private AsignacionRequest solicitud() {
        var solicitud = new AsignacionRequest();
        solicitud.setProfesorId(2L);
        solicitud.setTema("Violencia intrafamiliar");
        return solicitud;
    }
}
