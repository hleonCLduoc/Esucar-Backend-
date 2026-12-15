package cl.esucar.tutor.model;
import jakarta.persistence.*;
@Entity @Table(name="dispositivos_push")
public class DispositivoPush {
    @Id @Column(length=512) public String token;
    @Column(nullable=false) public Long usuarioId;
}
