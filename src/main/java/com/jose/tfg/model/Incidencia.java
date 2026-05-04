package com.jose.tfg.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name ="incidencia")
public class Incidencia {

    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional =false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoIncidencia tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable =false)
    private EstadoIncidencia estado= EstadoIncidencia.ABIERTA;

    @Column(nullable = false, length =255)
    private String motivo;

    @Column(name="creado_en")
    private LocalDateTime creadoEn;

    public Incidencia() {
    }

    public Long getId() {
        return id;
    }

    public Pedido getPedido() {return pedido;}

    public void setPedido(Pedido pedido) {
        this.pedido =pedido;
    }

    public TipoIncidencia getTipo() {
        return tipo;
    }

    public void setTipo(TipoIncidencia tipo) {
        this.tipo = tipo;
    }


    public EstadoIncidencia getEstado() {return estado;}

    public void setEstado(EstadoIncidencia estado) {
        this.estado=estado;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {this.motivo= motivo;}

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }



    public void setCreadoEn(LocalDateTime creadoEn) {this.creadoEn = creadoEn;}
}