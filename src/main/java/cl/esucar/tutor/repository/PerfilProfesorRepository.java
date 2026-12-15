package cl.esucar.tutor.repository;

import cl.esucar.tutor.model.PerfilProfesor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface PerfilProfesorRepository
        extends JpaRepository<PerfilProfesor, Long> {

    @Query("select p from PerfilProfesor p where p.id = :id")
    Optional<PerfilProfesor> buscarParaActualizar(@Param("id") Long id);
}
