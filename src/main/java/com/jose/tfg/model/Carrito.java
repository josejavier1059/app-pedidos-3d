package com.jose.tfg.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;



@Entity
@Table(name="carrito")
public class Carrito {

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;


    @ManyToOne(optional=false)
    @JoinColumn(name="usuario_id")
    private Usuario usuario;



    @Column(name="fecha_creacion")
    private LocalDateTime fechaCreacion;




    @Column(name="fecha_mod")
    private LocalDateTime fechaMod;


    public Long getId() { return id; }

    public Usuario getUsuario() { return usuario; }


    public void setUsuario(Usuario usuario) { this.usuario =usuario; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }

    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion=fechaCreacion; }

    public LocalDateTime getFechaMod() { return fechaMod; }
    public void setFechaMod(LocalDateTime fechaMod) { this.fechaMod = fechaMod; }
}
