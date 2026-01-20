package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="edicion_borrador")
public class EdicionBorrador {

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;


    @ManyToOne(optional=false)
    @JoinColumn(name="usuario_id")
    private Usuario usuario;



    @ManyToOne(optional=false)
    @JoinColumn(name="modelo_id")
    private Modelo3d modelo;




    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String configuracionJson;


    @Column(name="fecha_mod")
    private LocalDateTime fechaMod;



    public Long getId() { return id; }

    public Usuario getUsuario() { return usuario; }

    public void setUsuario(Usuario usuario) { this.usuario= usuario; }


    public Modelo3d getModelo() { return modelo; }


    public void setModelo(Modelo3d modelo) { this.modelo= modelo; }


    public String getConfiguracionJson() { return configuracionJson; }
    public void setConfiguracionJson(String configuracionJson) { this.configuracionJson=configuracionJson; }



    public LocalDateTime getFechaMod() { return fechaMod; }
    public void setFechaMod(LocalDateTime fechaMod) { this.fechaMod = fechaMod; }
}
