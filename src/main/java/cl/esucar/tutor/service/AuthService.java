package cl.esucar.tutor.service;

import cl.esucar.tutor.dto.*;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder encoder;
    private final Clock clock;
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();

    public AuthService(UsuarioRepository usuarioRepository,
                       BCryptPasswordEncoder encoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest registro) {
        String correo = normalizar(registro.getCorreo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw error(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        Rol rol = rolDelCorreo(correo);
        PasswordPolicy.validar(registro.getPassword());
        Usuario usuario = new Usuario(registro.getNombre().trim(), correo,
                encoder.encode(registro.getPassword()), rol);
        return respuesta(usuarioRepository.save(usuario));
    }

    public LoginResponse iniciarSesion(LoginRequest login) {
        String correo = normalizar(login.getCorreo());
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        // BCrypt no admite entradas mayores a 72 bytes.
        if (login.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !encoder.matches(login.getPassword(), usuario.getPasswordHash())) {
            throw error(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        Instant ahora = clock.instant();
        sesiones.entrySet().removeIf(e -> !ahora.isBefore(e.getValue().getVenceEn()));
        String token = UUID.randomUUID().toString();
        sesiones.put(token, new Sesion(correo, ahora.plus(Duration.ofHours(2))));
        return new LoginResponse(token, respuesta(usuario));
    }

    public UsuarioResponse obtenerUsuario(String autorizacion) {
        String token = extraerToken(autorizacion);
        Sesion sesion = sesiones.get(token);
        if (sesion == null) throw error(HttpStatus.UNAUTHORIZED, "La sesión no es válida");
        if (!clock.instant().isBefore(sesion.getVenceEn())) {
            sesiones.remove(token);
            throw error(HttpStatus.UNAUTHORIZED, "La sesión venció. Inicia sesión nuevamente");
        }
        Usuario usuario = usuarioRepository.findByCorreo(sesion.getCorreo()).orElse(null);
        if (usuario == null) {
            sesiones.remove(token);
            throw error(HttpStatus.UNAUTHORIZED, "La cuenta no está disponible");
        }
        return respuesta(usuario);
    }

    @Transactional
    public UsuarioResponse editarPerfil(String autorizacion, EditarPerfilRequest datos) {
        UsuarioResponse sesion = obtenerUsuario(autorizacion);
        Usuario usuario = usuarioBloqueado(sesion.getId());
        String correo = datos.correo() == null ? usuario.getCorreo() : normalizar(datos.correo());
        if ((rolDelCorreo(correo) == Rol.ESTUDIANTE) != (usuario.getRol() == Rol.ESTUDIANTE)) {
            throw error(HttpStatus.BAD_REQUEST, "No puedes cambiar de rol al editar el correo");
        }
        boolean cambiaCorreo = !correo.equals(usuario.getCorreo());
        if (cambiaCorreo && usuarioRepository.existsByCorreo(correo)) {
            throw error(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        String anterior = usuario.getCorreo();
        usuario.editarPerfil(datos.nombre().trim(), correo);
        UsuarioResponse resultado = respuesta(usuarioRepository.saveAndFlush(usuario));
        if (cambiaCorreo) invalidarSesiones(anterior);
        return resultado;
    }

    @Transactional
    public MensajeResponse cambiarPassword(String autorizacion, CambiarPasswordRequest datos) {
        UsuarioResponse sesion = obtenerUsuario(autorizacion);
        Usuario usuario = usuarioBloqueado(sesion.getId());
        if (datos.passwordActual().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !encoder.matches(datos.passwordActual(), usuario.getPasswordHash())) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña actual es incorrecta");
        }
        PasswordPolicy.validar(datos.passwordNueva());
        if (encoder.matches(datos.passwordNueva(), usuario.getPasswordHash())) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña nueva debe ser diferente de la actual");
        }
        usuario.cambiarPasswordHash(encoder.encode(datos.passwordNueva()));
        usuarioRepository.saveAndFlush(usuario);
        invalidarSesiones(usuario.getCorreo());
        return new MensajeResponse("Contraseña actualizada. Inicia sesión nuevamente");
    }

    public MensajeResponse cerrarSesion(String autorizacion) {
        obtenerUsuario(autorizacion);
        sesiones.remove(extraerToken(autorizacion));
        return new MensajeResponse("Sesión cerrada");
    }

    public void invalidarSesiones(String correo) {
        sesiones.entrySet().removeIf(e -> e.getValue().getCorreo().equals(correo));
    }

    private Usuario usuarioBloqueado(Long id) {
        return usuarioRepository.buscarParaActualizar(id)
                .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "La cuenta no está disponible"));
    }

    private String extraerToken(String autorizacion) {
        if (autorizacion == null || !autorizacion.startsWith("Bearer ")
                || autorizacion.substring(7).isBlank()) {
            throw error(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        return autorizacion.substring(7).trim();
    }

    private String normalizar(String correo) { return correo.trim().toLowerCase(Locale.ROOT); }

    private Rol rolDelCorreo(String correo) {
        if (correo.matches("^[^@\\s]+@alumno\\.esucar\\.cl$")) return Rol.ESTUDIANTE;
        if (correo.matches("^[^@\\s]+@profesor\\.esucar\\.cl$")) return Rol.PROFESOR;
        throw error(HttpStatus.BAD_REQUEST, "El correo no es válido");
    }

    private UsuarioResponse respuesta(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }

    private ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}
