package cl.esucar.tutor.repository;
import cl.esucar.tutor.model.Aviso;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AvisoRepository extends JpaRepository<Aviso,Long> { java.util.List<Aviso> findByUsuarioIdOrderByCreadoEnDesc(Long usuarioId); }
