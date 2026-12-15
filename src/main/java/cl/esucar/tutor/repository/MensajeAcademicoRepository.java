package cl.esucar.tutor.repository;
import cl.esucar.tutor.model.MensajeAcademico;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MensajeAcademicoRepository extends JpaRepository<MensajeAcademico,Long> { java.util.List<MensajeAcademico> findByRemitenteIdOrDestinatarioIdOrderByCreadoEnAsc(Long a, Long b); }
