package com.jose.tfg.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "pedido_estado_historial")
public class PedidoEstadoHistorial {

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch =FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;


    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", nullable = false, length = 50)
    private PedidoEstado estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name ="estado_nuevo",nullable = false, length = 50)
    private PedidoEstado estadoNuevo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name ="usuario_id")
    private Usuario usuario;



    @Column(name= "motivo", length = 500)
    private String motivo;

    @Column(name = "origen", length = 40,nullable= false)
    private String origen;


    @Column(name ="fecha", nullable= false)
    private LocalDateTime fecha;

    public PedidoEstadoHistorial() { }

    public Long getId() { return id; }


    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }




    public PedidoEstado getEstadoAnterior() { return estadoAnterior; }
    public void setEstadoAnterior(PedidoEstado estadoAnterior) { this.estadoAnterior= estadoAnterior;}

    public PedidoEstado getEstadoNuevo() { return estadoNuevo; }
    public void setEstadoNuevo(PedidoEstado estadoNuevo) { this.estadoNuevo = estadoNuevo; }


    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario=usuario; }


    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo;}



    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha= fecha; }
}