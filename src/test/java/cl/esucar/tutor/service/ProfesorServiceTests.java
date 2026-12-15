package cl.esucar.tutor.service;

import cl.esucar.tutor.dto.PerfilProfesorRequest;
import cl.esucar.tutor.dto.UsuarioResponse;
import cl.esucar.tutor.model.PerfilProfesor;
import cl.esucar.tutor.model.Rol;
import cl.esucar.tutor.model.Usuario;
import cl.esucar.tutor.repository.PerfilProfesorRepository;
import cl.esucar.tutor.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfesorServiceTests {

    private final PerfilProfesorRepository perfiles = mock(PerfilProfesorRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final ProfesorService servicio = new ProfesorService(perfiles, usuarios);

    @Test
    void guardaElPerfilAsociadoALaCuentaYDevuelveSusDatos() {
        Usuario cuenta = cuenta(Rol.PROFESOR);
        when(usuarios.buscarParaActualizar(12L)).thenReturn(Optional.of(cuenta));
        when(perfiles.save(any(PerfilProfesor.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        var resultado = servicio.guardarPerfil(
                new UsuarioResponse(12L, "Nombre enviado", "prueba@profesor.esucar.cl", Rol.PROFESOR),
                perfil()
        );

        assertEquals(12L, resultado.getId());
        assertEquals("Nombre de la cuenta", resultado.getNombre());
        assertEquals(3, resultado.getCuposDisponibles());
        verify(perfiles).save(any(PerfilProfesor.class));
    }

    @Test
    void otroServicioRecuperaPerfilesDelRepositorioYCalculaCoincidencias() {
        var guardado = new PerfilProfesor(cuenta(Rol.PROFESOR),
                "Legislación", "Violencia intrafamiliar", "Seguridad comunitaria", 3);
        when(perfiles.findAll()).thenReturn(List.of(guardado));
        var otroServicio = new ProfesorService(perfiles, usuarios);

        var coincidencias = otroServicio.buscarCoincidencias("Legislación", List.of());

        assertEquals(1, coincidencias.size());
        assertEquals(100, coincidencias.get(0).getPuntaje());
        assertTrue(otroServicio.buscarCoincidencias("Legislación", List.of(12L)).isEmpty());
    }

    @Test
    void noGuardaUnPerfilCuandoLaCuentaEsEstudiante() {
        Usuario cuenta = cuenta(Rol.ESTUDIANTE);
        when(usuarios.buscarParaActualizar(12L)).thenReturn(Optional.of(cuenta));

        var error = assertThrows(ResponseStatusException.class, () -> servicio.guardarPerfil(
                new UsuarioResponse(12L, "Alumno", "prueba@alumno.esucar.cl", Rol.ESTUDIANTE),
                perfil()
        ));

        assertEquals(403, error.getStatusCode().value());
        verify(perfiles, never()).save(any());
    }

    private Usuario cuenta(Rol rol) {
        Usuario cuenta = mock(Usuario.class);
        when(cuenta.getId()).thenReturn(12L);
        when(cuenta.getNombre()).thenReturn("Nombre de la cuenta");
        when(cuenta.getRol()).thenReturn(rol);
        return cuenta;
    }

    private PerfilProfesorRequest perfil() {
        var perfil = new PerfilProfesorRequest();
        perfil.setEspecialidadPrincipal("Violencia intrafamiliar");
        perfil.setEspecialidadSecundaria("Seguridad comunitaria");
        perfil.setEspecialidadTerciaria("Investigación policial");
        perfil.setCuposDisponibles(3);
        return perfil;
    }
}
