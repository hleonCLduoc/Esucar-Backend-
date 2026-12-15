package cl.esucar.tutor.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="avisos")
public class Aviso {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public Long usuarioId;
    @Column(nullable=false,length=150) public String titulo;
    @Column(nullable=false,length=500) public String texto;
    public Long entregaId;
    @Column(nullable=false) public boolean leido=false;
    @Column(nullable=false) public Instant creadoEn=Instant.now();
}
