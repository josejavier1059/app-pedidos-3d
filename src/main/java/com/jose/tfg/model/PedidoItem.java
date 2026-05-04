package com.jose.tfg.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;





@Entity
@Table(name="pedido_item")
public class PedidoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    @JoinColumn(name="pedido_id")
    private Pedido pedido;


    @ManyToOne(optional=false)
    @JoinColumn(name="modelo_id")
    private Modelo3d modelo;

    @ManyToOne(optional=false)
    @JoinColumn(name="material_id")
    private Material material;

    private int cantidad;

    @Column(name="volumen_cm3")
    private Float volumenCm3;

    @Column(name="precio_unitario")
    private BigDecimal precioUnitario;

    @Column(name="precio_linea")
    private BigDecimal precioLinea;

    @Column(name="configuracion_json", columnDefinition="text")
    private String configuracionJson;

    @Column(name="stl_generado_ruta")
    private String stlGeneradoRuta;

    @Enumerated(EnumType.STRING)
    @Column(name="estado_generacion")
    private EstadoGeneracionStl estadoGeneracion= EstadoGeneracionStl.PENDIENTE;

    @Column(name="generado_en")
    private LocalDateTime generadoEn;

    @Column(name="error_generacion")
    private String errorGeneracion;

    @Column(name="fecha_creacion")
    private LocalDateTime fechaCreacion;

    public PedidoItem() { }

    public Long getId() { return id; }

    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido =pedido; }

    public Modelo3d getModelo() { return modelo; }
    public void setModelo(Modelo3d modelo) { this.modelo = modelo; }

    public Material getMaterial() { return material; }
    public void setMaterial(Material material) { this.material = material; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad=cantidad; }

    public Float getVolumenCm3() { return volumenCm3; }
    public void setVolumenCm3(Float volumenCm3) { this.volumenCm3 = volumenCm3; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario= precioUnitario; }

    public BigDecimal getPrecioLinea() { return precioLinea; }
    public void setPrecioLinea(BigDecimal precioLinea) { this.precioLinea = precioLinea; }

    public String getConfiguracionJson() { return configuracionJson; }
    public void setConfiguracionJson(String configuracionJson) { this.configuracionJson =configuracionJson; }

    public String getStlGeneradoRuta() { return stlGeneradoRuta; }
    public void setStlGeneradoRuta(String stlGeneradoRuta) { this.stlGeneradoRuta = stlGeneradoRuta; }

    public EstadoGeneracionStl getEstadoGeneracion() { return estadoGeneracion; }
    public void setEstadoGeneracion(EstadoGeneracionStl estadoGeneracion) { this.estadoGeneracion =estadoGeneracion; }

    public LocalDateTime getGeneradoEn() { return generadoEn; }
    public void setGeneradoEn(LocalDateTime generadoEn) { this.generadoEn = generadoEn; }

    public String getErrorGeneracion() { return errorGeneracion; }
    public void setErrorGeneracion(String errorGeneracion) { this.errorGeneracion = errorGeneracion; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}