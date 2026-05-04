package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="tracking_checkpoint")
public class TrackingCheckpoint {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    @JoinColumn(name="etiqueta_id")
    private EtiquetaEnvio etiqueta;


    @Column(nullable=false)
    private LocalDateTime fecha;

    @Column(nullable=false, length=120)
    private String titulo;



    @Column(length=700)
    private String detalle;

    private String ciudadQuery;
    private Double lat;
    private Double lon;


    public TrackingCheckpoint() {}

    public Long getId() { return id; }

    public EtiquetaEnvio getEtiqueta() { return etiqueta; }
    public void setEtiqueta(EtiquetaEnvio etiqueta) { this.etiqueta = etiqueta; }



    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha= fecha; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle =detalle; }


    public String getCiudadQuery() { return ciudadQuery; }
    public void setCiudadQuery(String ciudadQuery) { this.ciudadQuery = ciudadQuery; }


    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }

    public Double getLon() { return lon; }
    public void setLon(Double lon) { this.lon =lon; }
}