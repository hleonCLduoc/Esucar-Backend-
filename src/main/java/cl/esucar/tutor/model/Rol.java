package cl.esucar.tutor.model;
public enum Rol {
    ESTUDIANTE, PROFESOR, AYUDANTE, COORDINADOR;
    public boolean esDocente() { return this == PROFESOR || this == AYUDANTE; }
}
