package cl.esucar.tutor.service;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.dto.UsuarioResponse;
import cl.esucar.tutor.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service @Transactional
public class AcademicoService {
    private static final Logger log = LoggerFactory.getLogger(AcademicoService.class);
    private final EntregaRepository entregas;
    private final AsignacionRepository asignaciones;
    private final UsuarioRepository usuarios;
    private final PerfilProfesorRepository profesores;
    private final MensajeAcademicoRepository mensajes;
    private final AvisoRepository avisos;
    private final org.springframework.context.ApplicationEventPublisher eventos;
    public record EventoAviso(Long usuarioId, Long avisoId, String titulo, String texto) {}
    public AcademicoService(EntregaRepository e, AsignacionRepository a, UsuarioRepository u,
        PerfilProfesorRepository p, MensajeAcademicoRepository m, AvisoRepository n,
        org.springframework.context.ApplicationEventPublisher eventos) {
        entregas=e; asignaciones=a; usuarios=u; profesores=p; mensajes=m; avisos=n; this.eventos=eventos;
    }
    public void coordinador(UsuarioResponse u) { exigir(u.getRol()==Rol.COORDINADOR,"Solo el coordinador puede hacerlo"); }
    private void exigir(boolean ok,String msg) { if(!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN,msg); }
    private ResponseStatusException invalido(String msg) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,msg); }
    public boolean puedeVer(UsuarioResponse u,Long alumno) {
        if(u.getRol()==Rol.COORDINADOR) return true;
        if(u.getRol()==Rol.ESTUDIANTE) return u.getId().equals(alumno);
        return asignaciones.findById(alumno).map(a -> u.getId().equals(a.getProfesorId()) || u.getId().equals(a.getAyudanteId())).orElse(false);
    }
    public List<Map<String,Object>> listar(UsuarioResponse u) {
        return entregas.findAll().stream().filter(e->puedeVer(u,e.alumnoId))
            .sorted(Comparator.comparing((Entrega e)->e.actualizadoEn).reversed()).map(this::respuesta).toList();
    }
    public Entrega obtener(UsuarioResponse u, Long id) {
        Entrega e=entregas.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Entrega no disponible"));
        exigir(puedeVer(u,e.alumnoId),"No tienes acceso a este trabajo"); return e;
    }
    public Map<String,Object> respuesta(Entrega e) {
        Map<String,Object> r=new LinkedHashMap<>();
        r.put("id",e.id);r.put("version",e.version);r.put("alumnoId",e.alumnoId);
        r.put("alumnoNombre",usuarios.findById(e.alumnoId).map(Usuario::getNombre).orElse("Estudiante"));
        r.put("titulo",e.titulo);r.put("contenido",e.contenido);r.put("estado",e.estado);
        r.put("correcciones",e.correcciones);r.put("nota",e.nota);r.put("actualizadoEn",e.actualizadoEn);
        r.put("archivoNombre",e.archivoNombre);return r;
    }
    public Entrega guardar(UsuarioResponse u,Long id,String titulo,String contenido,Long version) {
        exigir(u.getRol()==Rol.ESTUDIANTE,"Solo el estudiante edita su trabajo");
        Entrega e=id==null?new Entrega():obtener(u,id);
        if(id!=null && (!e.estado.equals("BORRADOR")&&!e.estado.equals("CORREGIR"))) throw invalido("La entrega ya estÃ¡ enviada; espera la revisiÃ³n");
        if(id!=null && (version==null || version!=e.version)) throw new ResponseStatusException(HttpStatus.CONFLICT,"El trabajo cambiÃ³. Actualiza antes de guardar");
        e.alumnoId=u.getId();e.titulo=titulo.trim();e.contenido=contenido;e.actualizadoEn=Instant.now();
        return entregas.saveAndFlush(e);
    }
    public void eliminar(UsuarioResponse u,Long id) {
        Entrega e=obtener(u,id);exigir(u.getRol()==Rol.ESTUDIANTE && u.getId().equals(e.alumnoId),"Solo puedes eliminar tu propio borrador");
        if(!e.estado.equals("BORRADOR")) throw invalido("Solo puedes eliminar borradores no enviados");entregas.delete(e);
    }
    public Entrega adjuntar(UsuarioResponse u,Long id,byte[] bytes,String nombre,String tipo) {
        Entrega e=obtener(u,id);exigir(u.getRol()==Rol.ESTUDIANTE && u.getId().equals(e.alumnoId),"Solo el alumno adjunta documentos");
        if(!e.estado.equals("BORRADOR")&&!e.estado.equals("CORREGIR")) throw invalido("No puedes modificar una entrega enviada");
        if(bytes.length==0||bytes.length>5*1024*1024) throw invalido("El archivo debe tener entre 1 byte y 5 MB");
        String n=nombre==null?"documento.pdf":nombre.replaceAll("[^a-zA-Z0-9._ -]","_");
        if(!(n.toLowerCase().endsWith(".pdf")||n.toLowerCase().endsWith(".docx"))) throw invalido("Adjunta PDF o DOCX");
        boolean pdf=bytes.length>=5 && new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-");
        boolean zip=bytes.length>=2 && bytes[0]=='P' && bytes[1]=='K';
        if((n.toLowerCase().endsWith(".pdf")&&!pdf)||(n.toLowerCase().endsWith(".docx")&&!zip)) throw invalido("El archivo no coincide con su extensiÃ³n");
        e.archivo=bytes;e.archivoNombre=n;e.archivoTipo=pdf?"application/pdf":"application/vnd.openxmlformats-officedocument.wordprocessingml.document";e.actualizadoEn=Instant.now();return entregas.saveAndFlush(e);
    }
    public Entrega enviar(UsuarioResponse u,Long id) {
        Entrega e=obtener(u,id);exigir(u.getRol()==Rol.ESTUDIANTE && e.alumnoId.equals(u.getId()),"Solo el autor envÃ­a su trabajo");
        if(!e.estado.equals("BORRADOR")&&!e.estado.equals("CORREGIR")) throw invalido("Ya estÃ¡ enviada");
        if(e.contenido.trim().length()<20 || e.archivo==null) throw invalido("Completa el contenido y adjunta el documento antes de enviar");
        Asignacion a=asignaciones.findById(u.getId()).orElseThrow(()->invalido("Primero elige un profesor"));
        e.estado="ENVIADO";e.actualizadoEn=Instant.now();
        avisar(a.getProfesorId(),"Nueva entrega para revisar","Tienes un trabajo pendiente de revisiÃ³n",e.id);
        if(a.getAyudanteId()!=null) avisar(a.getAyudanteId(),"Nueva entrega para revisar","Tienes un trabajo pendiente de revisiÃ³n",e.id);
        return entregas.saveAndFlush(e);
    }
    public Entrega revisar(UsuarioResponse u,Long id,String comentario,Double nota,boolean aprobar) {
        Entrega e=obtener(u,id);exigir(u.getRol().esDocente(),"La revisiÃ³n corresponde al profesor asignado");
        if(!e.estado.equals("ENVIADO")) throw invalido("Solo se revisan trabajos enviados");
        Asignacion a=asignaciones.findById(e.alumnoId).orElseThrow(()->invalido("Falta asignaciÃ³n"));
        if(aprobar) exigir(u.getId().equals(a.getProfesorId()),"El ayudante puede observar, pero solo el profesor de asignatura aprueba");
        if(aprobar && nota==null) throw invalido("Ingresa una nota de 1 a 7");
        e.estado=aprobar?"REVISADO":"CORREGIR";e.correcciones=comentario;e.nota=nota;e.revisorId=u.getId();e.actualizadoEn=Instant.now();
        avisar(e.alumnoId,"Tu trabajo fue revisado",aprobar?"Tu profesor registrÃ³ la evaluaciÃ³n":"Hay correcciones que debes revisar",e.id);
        return entregas.saveAndFlush(e);
    }
    public void avisar(Long usuario,String titulo,String texto,Long entrega) {
        try {
            Aviso a=new Aviso();a.usuarioId=usuario;a.titulo=titulo;a.texto=texto;a.entregaId=entrega;
            a=avisos.saveAndFlush(a);
            eventos.publishEvent(new EventoAviso(usuario,a.id,titulo,texto));
        } catch (RuntimeException ex) {
            log.warn("No se pudo guardar el aviso para usuario {}: {}", usuario, ex.getMessage());
        }
    }
    public void completarAsignacion(Long alumno) {
        Asignacion a=asignaciones.findById(alumno).orElseThrow();
        if(a.getAyudanteId()==null) {
            profesores.findAll().stream().map(PerfilProfesor::comoRespuesta)
                .filter(p->!p.getId().equals(a.getProfesorId()) && p.getEspecialidadSecundaria().equalsIgnoreCase(a.comoRespuesta().tema()))
                .sorted(Comparator.comparing(Profesor::getId)).findFirst().ifPresent(p->a.establecerAyudante(p.getId()));
        }
        avisar(a.getProfesorId(),"Nuevo alumno asignado","Un estudiante se ha incorporado a tu especialidad",null);
        if(a.getAyudanteId()!=null) avisar(a.getAyudanteId(),"Nuevo alumno para apoyar","Se te asignÃ³ como profesor ayudante por tu especialidad secundaria",null);
    }
    public List<Map<String,Object>> asignaciones(UsuarioResponse u) {
        return asignaciones.findAll().stream().filter(a->puedeVer(u,a.comoRespuesta().alumnoId())).map(a->{
            Map<String,Object> r=new LinkedHashMap<>();var d=a.comoRespuesta();
            r.put("alumnoId",d.alumnoId());r.put("alumnoNombre",usuarios.findById(d.alumnoId()).map(Usuario::getNombre).orElse("Estudiante"));
            r.put("profesorId",d.profesorId());r.put("nombreProfesor",d.nombreProfesor());r.put("tema",d.tema());r.put("ayudanteId",a.getAyudanteId());
            r.put("nombreAyudante",a.getAyudanteId()==null?null:usuarios.findById(a.getAyudanteId()).map(Usuario::getNombre).orElse(null));return r;
        }).toList();
    }
    public void reasignar(UsuarioResponse u,Long alumno,Long profesor) {
        coordinador(u);
        usuarios.buscarParaActualizar(alumno).orElseThrow(()->invalido("Alumno no disponible"));
        Asignacion a=asignaciones.findById(alumno).orElseThrow(()->invalido("El alumno todavÃ­a no tiene una asignaciÃ³n"));
        if(a.getProfesorId().equals(profesor)) return;
        // Bloquear ambos profesores en orden estable evita interbloqueos entre reasignaciones.
        Long anterior=a.getProfesorId();
        PerfilProfesor primero=profesores.buscarParaActualizar(Math.min(anterior,profesor)).orElseThrow(()->invalido("Profesor no disponible"));
        PerfilProfesor segundo=profesores.buscarParaActualizar(Math.max(anterior,profesor)).orElseThrow(()->invalido("Profesor no disponible"));
        PerfilProfesor nuevo=profesor.equals(primero.comoRespuesta().getId())?primero:segundo;
        PerfilProfesor viejo=anterior.equals(primero.comoRespuesta().getId())?primero:segundo;
        a.reasignar(nuevo);a.establecerAyudante(null);completarAsignacion(alumno);
        avisar(alumno,"Profesor actualizado","El coordinador acadÃ©mico actualizÃ³ tu asignaciÃ³n",null);
        avisar(anterior,"AsignaciÃ³n actualizada","El coordinador reasignÃ³ uno de tus alumnos",null);
    }
    public List<Map<String,Object>> contactos(UsuarioResponse u) {
        exigir(u.getRol()!=Rol.ESTUDIANTE,"Los estudiantes no tienen acceso a este directorio");
        return usuarios.findAll().stream().filter(x->u.getRol()==Rol.COORDINADOR?x.getRol().esDocente():x.getRol()==Rol.COORDINADOR)
            .map(x->Map.<String,Object>of("id",x.getId(),"nombre",x.getNombre(),"rol",x.getRol().name())).toList();
    }
    public List<MensajeAcademico> mensajes(UsuarioResponse u) {
        exigir(u.getRol()!=Rol.ESTUDIANTE,"Sin acceso a mensajerÃ­a acadÃ©mica");
        return mensajes.findByRemitenteIdOrDestinatarioIdOrderByCreadoEnAsc(u.getId(),u.getId());
    }
    public MensajeAcademico escribir(UsuarioResponse u,Long destino,String texto) {
        Usuario d=usuarios.findById(destino).orElseThrow(()->invalido("Destinatario no disponible"));
        exigir((u.getRol()==Rol.COORDINADOR&&d.getRol().esDocente()) || (u.getRol().esDocente()&&d.getRol()==Rol.COORDINADOR),"Solo se permite mensajerÃ­a entre coordinador y profesores");
        MensajeAcademico m=new MensajeAcademico();m.remitenteId=u.getId();m.destinatarioId=destino;m.texto=texto.trim();
        avisar(destino,"Nuevo mensaje acadÃ©mico","Tienes un mensaje pendiente en ESUCAR",null);return mensajes.save(m);
    }
}
