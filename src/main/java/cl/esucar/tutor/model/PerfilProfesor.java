package cl.esucar.tutor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "profesores")
public class PerfilProfesor {

    @Id
    @Column(name = "usuario_id")
    private Long id;

    @OneToOne(optional = false)
    @MapsId
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 100)
    private String especialidadPrincipal;

    @Column(nullable = false, length = 100)
    private String especialidadSecundaria;

    @Column(nullable = false, length = 100)
    private String especialidadTerciaria;

    @Column(nullable = false)
    private int cuposDisponibles;

    protected PerfilProfesor() {
    }

    public PerfilProfesor(
            Usuario usuario,
            String principal,
            String secundaria,
            String terciaria,
            int cuposDisponibles
    ) {
        this.id = usuario.getId();
        this.usuario = usuario;
        this.especialidadPrincipal = principal;
        this.especialidadSecundaria = secundaria;
        this.especialidadTerciaria = terciaria;
        this.cuposDisponibles = cuposDisponibles;
    }

    public Profesor comoRespuesta() {
        return new Profesor(
                id,
                usuario.getNombre(),
                especialidadPrincipal,
                especialidadSecundaria,
                especialidadTerciaria,
                cuposDisponibles
        );
    }

    public boolean puedeSerTitular() { return usuario.getRol() == Rol.PROFESOR; }

    public void liberarCupo() { cuposDisponibles++; }

    public void reservarCupo() {
        if (cuposDisponibles <= 0) {
            throw new IllegalStateException("El profesor no tiene cupos disponibles");
        }
        cuposDisponibles--;
    }
}
