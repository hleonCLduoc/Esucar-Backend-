package cl.esucar.tutor.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="mensajes_academicos")
public class MensajeAcademico {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public Long remitenteId;
    @Column(nullable=false) public Long destinatarioId;
    @Column(nullable=false,length=3000) public String texto;
    @Column(nullable=false) public Instant creadoEn=Instant.now();
}
