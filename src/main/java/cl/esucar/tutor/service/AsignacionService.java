package cl.esucar.tutor.service;

import cl.esucar.tutor.dto.AsignacionRequest;
import cl.esucar.tutor.dto.AsignacionResponse;
import cl.esucar.tutor.dto.UsuarioResponse;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class AsignacionService {
    @PersistenceContext
    private EntityManager entityManager;
    private final UsuarioRepository usuarios;
    private final PerfilProfesorRepository profesores;
    private final AsignacionRepository asignaciones;
    private final ProfesorService profesorService;

    public AsignacionService(UsuarioRepository usuarios,
                             PerfilProfesorRepository profesores,
                             AsignacionRepository asignaciones,
                             ProfesorService profesorService) {
        this.usuarios = usuarios;
        this.profesores = profesores;
        this.asignaciones = asignaciones;
        this.profesorService = profesorService;
    }

    @Transactional
    public AsignacionResponse aceptar(UsuarioResponse sesion, AsignacionRequest solicitud) {
        Usuario alumno = usuarios.buscarParaActualizar(sesion.getId())
                .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "La cuenta no estÃ¡ disponible"));
        exigirEstudiante(alumno.getRol());

        if (asignaciones.existsById(alumno.getId())) {
            throw error(HttpStatus.CONFLICT, "Ya tienes un profesor asignado");
        }
        if (!profesorService.esTemaValido(solicitud.getTema())) {
            throw error(HttpStatus.BAD_REQUEST, "Selecciona un tema vÃ¡lido de /api/temas");
        }

        PerfilProfesor profesor = profesores.buscarParaActualizar(solicitud.getProfesorId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "El profesor no existe"));
        if (!profesor.puedeSerTitular()) { throw error(HttpStatus.BAD_REQUEST, "Selecciona un profesor de asignatura"); }

        // Los cupos ya no limitan la asignación; el coordinador solo consulta totales.
        Asignacion asignacion = new Asignacion(alumno, profesor, solicitud.getTema().trim());
        try {
            if (entityManager != null) {
                entityManager.persist(asignacion);
                entityManager.flush();
            } else {
                asignaciones.save(asignacion);
            }
            Profesor datos = profesor.comoRespuesta();
            return new AsignacionResponse(alumno.getId(), datos.getId(), datos.getNombre(), solicitud.getTema().trim());
        } catch (RuntimeException ex) {
            Throwable causa = ex;
            while (causa.getCause() != null) causa = causa.getCause();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar la asignación: " + causa.getClass().getSimpleName(), ex);
        }
    }

    @Transactional(readOnly = true)
    public AsignacionResponse consultar(UsuarioResponse sesion) {
        exigirEstudiante(sesion.getRol());
        return asignaciones.findById(sesion.getId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "TodavÃ­a no tienes profesor asignado"))
                .comoRespuesta();
    }

    private void exigirEstudiante(Rol rol) {
        if (rol != Rol.ESTUDIANTE) {
            throw error(HttpStatus.FORBIDDEN, "Esta operaciÃ³n es solo para estudiantes");
        }
    }

    private ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}
