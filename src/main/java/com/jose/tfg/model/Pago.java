package com.jose.tfg.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="pago")
public class Pago {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    @JoinColumn(name="pedido_id")
    private Pedido pedido;

    @Column(name="importe", nullable=false)
    private BigDecimal importe;

    @Column(name="moneda")
    private String moneda = "EUR";

    @Enumerated(EnumType.STRING)
    private PagoEstado estado = PagoEstado.PENDIENTE;

    @Column(name="proveedor")
    private String proveedor;

    // este es para el sesionid de stripe
    @Column(name="referencia")
    private String referencia;

    @Column(name="fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name="fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    public Pago() { }

    public Long getId() { return id; }


    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido= pedido; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }


    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda =moneda; }

    public PagoEstado getEstado() { return estado; }
    public void setEstado(PagoEstado estado) { this.estado =estado; }


    public String getProveedor() { return proveedor; }
    public void setProveedor(String proveedor) { this.proveedor = proveedor; }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia= referencia; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }


    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
}
