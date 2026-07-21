package com.jose.tfg.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="pedido")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(optional=false)
    @JoinColumn(name="cliente_id")
    private Usuario cliente;

    @ManyToOne
    @JoinColumn(name="empleado_id")
    private Usuario empleadoAsignado;

    @Column(name="fecha_asignacion")
    private LocalDateTime fechaAsignacion;

    @Column(name="fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Enumerated(EnumType.STRING)
    private PedidoEstado estado = PedidoEstado.PENDIENTE;

    @Column(name="precio_total")
    private BigDecimal precioTotal;

    @Column(name="tiempo_estimado")
    private Integer tiempoEstimado;

    @Column(name="configuracion_json",columnDefinition="text")
    private String configuracionJson;

    @Column(name="fecha_ultimo_cambio_estado")
    private LocalDateTime fechaUltimoCambioEstado;
    @Column(name="fecha_ultimo_aviso_cola")
    private LocalDateTime fechaUltimoAvisoCola;

    @Column(name="motivo_estado", length = 500)
    private String motivoEstado;

    @OneToMany(mappedBy="pedido", cascade = CascadeType.ALL, orphanRemoval= true)
    private List<PedidoItem> items = new ArrayList<>();

    public Pedido() { }

    public Long getId() { return id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public Usuario getCliente() { return cliente; }
    public void setCliente(Usuario cliente) { this.cliente= cliente; }

    public Usuario getEmpleadoAsignado() { return empleadoAsignado; }
    public void setEmpleadoAsignado(Usuario empleadoAsignado) { this.empleadoAsignado =empleadoAsignado; }

    public LocalDateTime getFechaAsignacion() { return fechaAsignacion; }
    public void setFechaAsignacion(LocalDateTime fechaAsignacion) { this.fechaAsignacion = fechaAsignacion; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public PedidoEstado getEstado() { return estado; }
    public void setEstado(PedidoEstado estado) { this.estado = estado; }

    public BigDecimal getPrecioTotal() { return precioTotal; }
    public void setPrecioTotal(BigDecimal precioTotal) { this.precioTotal= precioTotal; }

    public Integer getTiempoEstimado() { return tiempoEstimado; }
    public void setTiempoEstimado(Integer tiempoEstimado) { this.tiempoEstimado = tiempoEstimado; }

    public String getConfiguracionJson() { return configuracionJson; }
    public void setConfiguracionJson(String configuracionJson) { this.configuracionJson= configuracionJson; }

    public LocalDateTime getFechaUltimoCambioEstado() { return fechaUltimoCambioEstado; }
    public void setFechaUltimoCambioEstado(LocalDateTime fechaUltimoCambioEstado) { this.fechaUltimoCambioEstado = fechaUltimoCambioEstado; }

    public LocalDateTime getFechaUltimoAvisoCola() {return fechaUltimoAvisoCola;}

    public void setFechaUltimoAvisoCola(LocalDateTime fechaUltimoAvisoCola) {
        this.fechaUltimoAvisoCola=fechaUltimoAvisoCola;
    }

    public String getMotivoEstado() { return motivoEstado; }
    public void setMotivoEstado(String motivoEstado) { this.motivoEstado = motivoEstado; }

    public List<PedidoItem> getItems() { return items; }
    public void setItems(List<PedidoItem> items) { this.items = items; }
}