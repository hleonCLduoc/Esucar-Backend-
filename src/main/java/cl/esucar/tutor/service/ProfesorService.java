package cl.esucar.tutor.service;

import cl.esucar.tutor.model.Coincidencia;
import cl.esucar.tutor.model.Profesor;
import cl.esucar.tutor.model.PerfilProfesor;
import cl.esucar.tutor.model.Rol;
import cl.esucar.tutor.model.Usuario;
import cl.esucar.tutor.repository.PerfilProfesorRepository;
import cl.esucar.tutor.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import cl.esucar.tutor.dto.PerfilProfesorRequest;
import cl.esucar.tutor.dto.UsuarioResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ProfesorService {

    private final List<String> temas = List.of(
            "Violencia intrafamiliar",
            "Legislación",
            "Seguridad comunitaria",
            "Investigación policial"
    );

    private final PerfilProfesorRepository perfilProfesorRepository;
    private final UsuarioRepository usuarioRepository;

    public ProfesorService(
            PerfilProfesorRepository perfilProfesorRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.perfilProfesorRepository = perfilProfesorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<String> obtenerTemas() {
        return temas;
    }

    @Transactional(readOnly = true)
    public List<Profesor> obtenerProfesores() {
        return perfilProfesorRepository.findAll().stream()
                .filter(PerfilProfesor::puedeSerTitular)
                .map(PerfilProfesor::comoRespuesta)
                .toList();
    }

    public boolean esTemaValido(String tema) {
        if (tema == null || tema.isBlank()) {
            return false;
        }

        for (String temaDisponible : temas) {
            if (temaDisponible.equalsIgnoreCase(tema.trim())) {
                return true;
            }
        }

        return false;
    }

    @Transactional(readOnly = true)
    public List<Coincidencia> buscarCoincidencias(
            String tema,
            List<Long> excluidos
    ) {
        List<Coincidencia> resultados = new ArrayList<>();

        for (Profesor profesor : obtenerProfesores()) {

            if (excluidos.contains(profesor.getId())) {
                continue;
            }

            int puntaje;
            String motivo;

            if (tema.trim().equalsIgnoreCase(
                    profesor.getEspecialidadPrincipal()
            )) {
                puntaje = 100;
                motivo = "Coincide con su especialidad principal";

            } else if (tema.trim().equalsIgnoreCase(
                    profesor.getEspecialidadSecundaria()
            )) {
                puntaje = 75;
                motivo = "Coincide con su especialidad secundaria";

            } else if (tema.trim().equalsIgnoreCase(
                    profesor.getEspecialidadTerciaria()
            )) {
                puntaje = 50;
                motivo = "Coincide con su especialidad terciaria";

            } else {
                puntaje = 25;
                motivo = "Disponible como apoyo general";
            }

            resultados.add(
                    new Coincidencia(profesor, puntaje, motivo)
            );
        }

        resultados.sort(
                Comparator.comparingInt(
                        Coincidencia::getPuntaje
                ).reversed().thenComparing(c -> c.getProfesor().getId())
        );

        return resultados;
    }

    @Transactional
    public Profesor guardarPerfil(
            UsuarioResponse usuario,
            PerfilProfesorRequest perfil
    ) {
        Usuario cuenta = usuarioRepository.buscarParaActualizar(usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "La cuenta no estÃ¡ disponible"
                ));

        if (!cuenta.getRol().esDocente()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los profesores pueden configurar este perfil"
            );
        }

        String principal = perfil.getEspecialidadPrincipal().trim();
        String secundaria = perfil.getEspecialidadSecundaria().trim();
        String terciaria = perfil.getEspecialidadTerciaria().trim();

        if (!esTemaValido(principal)
                || !esTemaValido(secundaria)
                || !esTemaValido(terciaria)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona especialidades de la lista de temas"
            );
        }

        if (principal.equalsIgnoreCase(secundaria)
                || principal.equalsIgnoreCase(terciaria)
                || secundaria.equalsIgnoreCase(terciaria)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Las tres especialidades deben ser diferentes"
            );
        }

        perfilProfesorRepository.buscarParaActualizar(usuario.getId());

        PerfilProfesor profesor = new PerfilProfesor(
                cuenta,
                principal,
                secundaria,
                terciaria,
                perfil.getCuposDisponibles()
        );

        return perfilProfesorRepository.save(profesor).comoRespuesta();
    }
}
