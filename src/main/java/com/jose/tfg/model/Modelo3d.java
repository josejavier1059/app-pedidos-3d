package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Column;

@Entity
@Table(name= "modelo3d")
public class Modelo3d {


    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;




    @Column(nullable =false, length=100)
    private String nombre;


    @Lob
    private String descripcion;




    @Column(name="archivo_ruta",nullable=false)
    private String archivoRuta;


    @Column(name="nombre_archivo_original")
    private String nombreArchivoOriginal;



    @Column(name="tamano_bytes")
    private Long tamanoBytes;


    @Column(length =64)
    private String sha256;






    @Column(name="es_predisenado")
    private boolean esPredisenado=false;





    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private VisibilidadModelo visibilidad=VisibilidadModelo.PRIVADO;





    @ManyToOne(fetch =FetchType.LAZY)
    @JoinColumn(name="propietario_id")
    private Usuario propietario;




    @Column(name="fecha_subida")
    private LocalDateTime fechaSubida=LocalDateTime.now();

    @Column(nullable = false)
    private boolean eliminado = false;


    @Column(name = "fecha_eliminado")
    private LocalDateTime fechaEliminado;



    @jakarta.persistence.Column(name="preview_ruta")
    private String previewRuta;



    @Column(name="volumen_cm3")
    private Float volumenCm3;


    @Column(name="altura_max")
    private Float alturaMax;


    @Column(name="ancho_max")
    private Float anchoMax;

    @Column(name="largo_max")
    private Float largoMax;



    @Enumerated(EnumType.STRING)
    @Column(name="nivel_soporte")
    private NivelSoporte nivelSoporte;




    public Float getVolumenCm3() { return volumenCm3; }

    public void setVolumenCm3(Float volumenCm3) { this.volumenCm3 =volumenCm3; }

    public Float getAnchoMax() { return anchoMax; }

    public void setAnchoMax(Float anchoMax) { this.anchoMax= anchoMax; }


    public Float getLargoMax() { return largoMax; }

    public void setLargoMax(Float largoMax) { this.largoMax =largoMax; }



    public Float getAlturaMax() { return alturaMax; }

    public void setAlturaMax(Float alturaMax) { this.alturaMax= alturaMax; }



    public NivelSoporte getNivelSoporte() { return nivelSoporte; }


    public void setNivelSoporte(NivelSoporte nivelSoporte) { this.nivelSoporte=nivelSoporte; }


    public String getPreviewRuta() {return previewRuta;}



    public void setPreviewRuta(String previewRuta) {this.previewRuta=previewRuta;}



    public Modelo3d() {}



    public Long getId() {return id;}

    public void setId(Long id) {this.id= id;}



    public String getNombre() {return nombre;}


    public void setNombre(String nombre) {this.nombre =nombre;}



    public String getDescripcion() {return descripcion;}

    public void setDescripcion(String descripcion) {this.descripcion =descripcion;}



    public String getArchivoRuta() {return archivoRuta;}


    public void setArchivoRuta(String archivoRuta) {this.archivoRuta = archivoRuta;}



    public String getNombreArchivoOriginal() {return nombreArchivoOriginal;}

    public void setNombreArchivoOriginal(String nombreArchivoOriginal) {this.nombreArchivoOriginal= nombreArchivoOriginal;}



    public Long getTamanoBytes() {return tamanoBytes;}
    public void setTamanoBytes(Long tamanoBytes) {this.tamanoBytes =tamanoBytes;}



    public String getSha256() {return sha256;}

    public void setSha256(String sha256) {this.sha256 =sha256;}



    public boolean isEsPredisenado() {return esPredisenado;}
    public void setEsPredisenado(boolean esPredisenado) {this.esPredisenado = esPredisenado;}



    public VisibilidadModelo getVisibilidad() {return visibilidad;}
    public void setVisibilidad(VisibilidadModelo visibilidad) {this.visibilidad= visibilidad;}



    public Usuario getPropietario() {return propietario;}

    public void setPropietario(Usuario propietario) {this.propietario = propietario;}



    public LocalDateTime getFechaSubida() {return fechaSubida;}



    public void setFechaSubida(LocalDateTime fechaSubida) {this.fechaSubida =fechaSubida;}



    public boolean isEliminado() { return eliminado; }

    public void setEliminado(boolean eliminado) {this.eliminado = eliminado; }


    public LocalDateTime getFechaEliminado() {return fechaEliminado; }

    public void setFechaEliminado(LocalDateTime fechaEliminado) { this.fechaEliminado = fechaEliminado; }
}
