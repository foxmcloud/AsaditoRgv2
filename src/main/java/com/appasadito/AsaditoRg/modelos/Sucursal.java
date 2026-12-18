package com.appasadito.AsaditoRg.modelos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import javax.persistence.*;

@Entity
@Table(name = "sucursales", uniqueConstraints = @UniqueConstraint(columnNames = {"local_id", "clave"}))
public class Sucursal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "local_id")
    private Locales local;
    private String etiqueta;
    private String direccion;
    private String latitud;
    private String longitud;

    // La baja libera el domicilio y conserva la fila histórica.
    private String clave;
    private boolean activa = true;
    private boolean principal;

    protected Sucursal() {}

    public Sucursal(Locales local, boolean principal) {
        this.local = local;
        this.principal = principal;
    }

    public void actualizar(String etiqueta, String direccion, String latitud, String longitud) {
        this.etiqueta = etiqueta.trim();
        this.direccion = direccion.trim();
        this.latitud = latitud;
        this.longitud = longitud;
        this.clave = this.direccion.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }

    public int getId() { return id; }
    @JsonIgnore public Locales getLocal() { return local; }
    public int getLocalId() { return local.getId(); }
    public String getNombre() { return local.getNombre() + " · " + (etiqueta.isEmpty() ? "Principal" : etiqueta); }
    public String getEtiqueta() { return etiqueta; }
    public String getDireccion() { return direccion; }
    public String getCoordenada_x() { return latitud; }
    public String getCoordenada_y() { return longitud; }
    public boolean isPrincipal() { return principal; }
    public boolean isActiva() { return activa && local.isActivo(); }
    public void darDeBaja() {
        activa = false;
        clave = null;
    }
}
