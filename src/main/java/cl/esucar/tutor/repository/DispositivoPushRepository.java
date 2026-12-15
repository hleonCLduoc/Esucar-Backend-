package cl.esucar.tutor.repository;
import cl.esucar.tutor.model.DispositivoPush;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DispositivoPushRepository extends JpaRepository<DispositivoPush,String> { java.util.List<DispositivoPush> findByUsuarioId(Long usuarioId); }
