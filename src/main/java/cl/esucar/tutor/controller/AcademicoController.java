package cl.esucar.tutor.controller;
import cl.esucar.tutor.service.*;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.dto.*;
import cl.esucar.tutor.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@RestController @RequestMapping("/api/academico")
public class AcademicoController {
    private final AuthService auth;
    private final AcademicoService servicio;
    private final AvisoRepository avisos;
    private final DispositivoPushRepository dispositivos;
    private final UsuarioRepository usuarios;
    private final PushDelivery push;
    private final PerfilProfesorRepository perfiles;
    private final ProfesorService profesorService;
    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder;
    public AcademicoController(AuthService a, AcademicoService s, AvisoRepository n,
        DispositivoPushRepository d, UsuarioRepository u, PushDelivery p, PerfilProfesorRepository perfiles,
        ProfesorService profesorService, org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder) {
        auth=a;servicio=s;avisos=n;dispositivos=d;usuarios=u;push=p;
        this.perfiles=perfiles;this.profesorService=profesorService;this.encoder=encoder;
    }
    public record Borrador(@NotBlank @Size(max=150) String titulo,@NotNull @Size(max=20000) String contenido,Long version) {}
    public record Revision(@NotBlank @Size(max=5000) String comentario,@DecimalMin("1.0") @DecimalMax("7.0") Double nota,boolean aprobar) {}
    public record Reasignacion(@NotNull @Positive Long profesorId) {}
    public record Mensaje(@NotNull @Positive Long destinatarioId,@NotBlank @Size(max=3000) String texto) {}
    public record Dispositivo(@NotBlank @Size(max=512) String token) {}
    public record CambioRol(@NotNull Rol rol) {}
    private UsuarioResponse usuario(String h) { return auth.obtenerUsuario(h); }
    @GetMapping("/entregas") public Object listar(@RequestHeader(value="Authorization",required=false) String h) { return servicio.listar(usuario(h)); }
    @PostMapping("/entregas") @ResponseStatus(HttpStatus.CREATED)
    public Object crear(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody Borrador b) {return servicio.respuesta(servicio.guardar(usuario(h),null,b.titulo(),b.contenido(),null));}
    @PutMapping("/entregas/{id}")
    public Object guardar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id,@Valid @RequestBody Borrador b) {return servicio.respuesta(servicio.guardar(usuario(h),id,b.titulo(),b.contenido(),b.version()));}
    @DeleteMapping("/entregas/{id}")
    public MensajeResponse eliminar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id) {servicio.eliminar(usuario(h),id);return new MensajeResponse("Borrador eliminado");}
    @PostMapping(value="/entregas/{id}/archivo",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object adjuntar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id,@RequestPart("archivo") MultipartFile f) throws java.io.IOException {return servicio.respuesta(servicio.adjuntar(usuario(h),id,f.getBytes(),f.getOriginalFilename(),f.getContentType()));}
    @GetMapping("/entregas/{id}/archivo")
    public ResponseEntity<byte[]> descargar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id) {
        var e=servicio.obtener(usuario(h),id);
        if(e.archivo==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No hay documento adjunto");
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(e.archivoTipo))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(e.archivoNombre).build().toString()).body(e.archivo);
    }
    @PostMapping("/entregas/{id}/enviar")
    public Object enviar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id) {return servicio.respuesta(servicio.enviar(usuario(h),id));}
    @PostMapping("/entregas/{id}/revision")
    public Object revisar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id,@Valid @RequestBody Revision r) {return servicio.respuesta(servicio.revisar(usuario(h),id,r.comentario(),r.nota(),r.aprobar()));}
    @GetMapping("/asignaciones") public Object asignaciones(@RequestHeader(value="Authorization",required=false) String h) {return servicio.asignaciones(usuario(h));}
    @PutMapping("/asignaciones/{alumnoId}") public MensajeResponse reasignar(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long alumnoId,@Valid @RequestBody Reasignacion r) {servicio.reasignar(usuario(h),alumnoId,r.profesorId());return new MensajeResponse("AsignaciÃ³n actualizada");}
    @GetMapping("/contactos") public Object contactos(@RequestHeader(value="Authorization",required=false) String h) {return servicio.contactos(usuario(h));}
    @GetMapping("/mensajes") public Object mensajes(@RequestHeader(value="Authorization",required=false) String h) {return servicio.mensajes(usuario(h));}
    @PostMapping("/mensajes") @ResponseStatus(HttpStatus.CREATED)
    public Object mensaje(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody Mensaje m) {return servicio.escribir(usuario(h),m.destinatarioId(),m.texto());}
    @GetMapping("/avisos") public Object avisos(@RequestHeader(value="Authorization",required=false) String h) {return avisos.findByUsuarioIdOrderByCreadoEnDesc(usuario(h).getId());}
    @PutMapping("/avisos/{id}/leido") @Transactional
    public MensajeResponse leido(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id) {
        var u=usuario(h);var a=avisos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(!u.getId().equals(a.usuarioId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        a.leido=true;return new MensajeResponse("Aviso leÃ­do");
    }
    @PostMapping("/dispositivos") @Transactional
    public MensajeResponse dispositivo(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody Dispositivo d) {
        var u=usuario(h);var p=dispositivos.findById(d.token()).orElseGet(DispositivoPush::new);p.token=d.token();p.usuarioId=u.getId();dispositivos.save(p);return new MensajeResponse("Dispositivo registrado");
    }
    @DeleteMapping("/dispositivos") @Transactional
    public MensajeResponse quitarDispositivo(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody Dispositivo d) {
        var u=usuario(h);dispositivos.findById(d.token()).filter(p->p.usuarioId.equals(u.getId())).ifPresent(dispositivos::delete);return new MensajeResponse("Dispositivo desvinculado");
    }
    @GetMapping("/push/estado") public Object estado(@RequestHeader(value="Authorization",required=false) String h) {servicio.coordinador(usuario(h));return Map.of("configurado",push.configurado());}
    @PutMapping("/usuarios/{id}/rol") @Transactional
    public MensajeResponse rol(@RequestHeader(value="Authorization",required=false) String h,@PathVariable Long id,@Valid @RequestBody CambioRol r) {
        var actor=usuario(h);servicio.coordinador(actor);
        var u=usuarios.buscarParaActualizar(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(actor.getId().equals(id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No puedes cambiar tu propio rol");
        if(u.getRol()==Rol.ESTUDIANTE || r.rol()==Rol.ESTUDIANTE) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Este flujo solo administra personal acadÃ©mico");
        u.cambiarRol(r.rol());auth.invalidarSesiones(u.getCorreo());return new MensajeResponse("Rol actualizado. La cuenta debe iniciar sesiÃ³n otra vez");
    }

    public record ProfesorNuevo(@NotBlank @Size(min=3,max=150) String nombre,
        @NotBlank @jakarta.validation.constraints.Email @jakarta.validation.constraints.Pattern(regexp="(?i)^[^@\\s]+@profesor\\.esucar\\.cl$") String correo,
        @NotBlank @Size(min=8,max=64) String password,@NotNull Rol rol,
        @NotBlank @Size(max=100) String especialidadPrincipal,@NotBlank @Size(max=100) String especialidadSecundaria,
        @NotBlank @Size(max=100) String especialidadTerciaria) {}
    @PostMapping("/profesores") @ResponseStatus(HttpStatus.CREATED) @Transactional
    public UsuarioResponse crearProfesor(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody ProfesorNuevo p) {
        servicio.coordinador(usuario(h));
        if(!p.rol().esDocente()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Solo se crean profesores o ayudantes desde este formulario");
        if(p.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La contraseña supera 72 bytes");
        var especialidades=List.of(p.especialidadPrincipal().trim(),p.especialidadSecundaria().trim(),p.especialidadTerciaria().trim());
        if(especialidades.stream().anyMatch(x->!profesorService.esTemaValido(x)) || especialidades.stream().map(x->x.toLowerCase(java.util.Locale.ROOT)).distinct().count()!=3)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Elige tres especialidades válidas y diferentes");
        String correo=p.correo().trim().toLowerCase(java.util.Locale.ROOT);
        if(usuarios.existsByCorreo(correo))throw new ResponseStatusException(HttpStatus.CONFLICT,"El correo ya está registrado");
        var u=usuarios.saveAndFlush(new Usuario(p.nombre().trim(),correo,encoder.encode(p.password()),p.rol()));
        perfiles.save(new PerfilProfesor(u,especialidades.get(0),especialidades.get(1),especialidades.get(2),0));
        return new UsuarioResponse(u.getId(),u.getNombre(),u.getCorreo(),u.getRol());
    }
}
