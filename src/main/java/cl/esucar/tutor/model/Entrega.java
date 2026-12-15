package cl.esucar.tutor.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="entregas")
public class Entrega {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Version public long version;
    @Column(nullable=false) public Long alumnoId;
    @Column(nullable=false,length=150) public String titulo;
    @Column(nullable=false,length=20000) public String contenido;
    @Column(nullable=false,length=25) public String estado="BORRADOR";
    @Column(length=5000) public String correcciones;
    public Double nota;
    public Long revisorId;
    @Column(nullable=false) public Instant actualizadoEn=Instant.now();
    @Column(length=200) public String archivoNombre;
    @Column(length=100) public String archivoTipo;
    @Column(columnDefinition="bytea") public byte[] archivo;
}
