package cl.esucar.tutor.repository;
import cl.esucar.tutor.model.Entrega;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EntregaRepository extends JpaRepository<Entrega,Long> { java.util.List<Entrega> findByAlumnoIdOrderByActualizadoEnDesc(Long alumnoId); }
