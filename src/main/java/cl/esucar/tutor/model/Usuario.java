package cl.esucar.tutor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name="usuarios")
public class Usuario {
    @Id@GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 250, unique = true)
    private String correo;

    @Column(name= "password_hash", nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;


    protected Usuario() {}

    public Usuario(String nombre, String correo, String passwordHash, Rol rol) {
        this.nombre = nombre;
        this.correo = correo;
        this.password = passwordHash;
        this.rol = rol;
    }

    public Long getId() {
        return id;
    }
    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public String getPasswordHash() {
        return password;
    }
    public Rol getRol() {
        return rol;
    }

    public void editarPerfil(String nombre, String correo) {
        this.nombre = nombre;
        this.correo = correo;
    }

    public void cambiarRol(Rol nuevo) { this.rol = nuevo; }

    public void cambiarPasswordHash(String hash) {
        this.password = hash;
    }
}
