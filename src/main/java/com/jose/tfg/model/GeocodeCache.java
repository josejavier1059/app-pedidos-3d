package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="geocode_cache")
public class GeocodeCache {


    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    @Column(name="query_normalizada", unique=true,length=220)
    private String queryNormalizada;

    private Double lat;
    private Double lon;

    private LocalDateTime actualizadoEn;


    public GeocodeCache() {}

    public Long getId() { return id; }


    public String getQueryNormalizada() { return queryNormalizada; }
    public void setQueryNormalizada(String queryNormalizada) { this.queryNormalizada = queryNormalizada; }


    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat=lat;}

    public Double getLon() { return lon; }
    public void setLon(Double lon) { this.lon=lon; }


    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { 
        this.actualizadoEn = actualizadoEn; 
    }
}