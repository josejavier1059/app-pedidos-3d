package com.jose.tfg.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="carrito_item")
public class CarritoItem {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;



    @ManyToOne(optional=false)
    @JoinColumn(name="carrito_id")
    private Carrito carrito;


    @ManyToOne(optional=false)
    @JoinColumn(name="modelo_id")
    private Modelo3d modelo;


    @ManyToOne(optional=false)
    @JoinColumn(name="material_id")
    private Material material;


    private int cantidad;


    private boolean soportes;



    @Enumerated(EnumType.STRING)
    private ResolucionImpresion resolucion;



    @Column(name="volumen_cm3")
    private Float volumenCm3;


    @Column(name="precio_unitario")
    private BigDecimal precioUnitario;


    @Column(name="precio_linea")
    private BigDecimal precioLinea;



    @Column(name="configuracion_json", columnDefinition= "text")
    private String configuracionJson;



    @Column(name="fecha_creacion")
    private LocalDateTime fechaCreacion;


    public Long getId() { return id; }


    public Carrito getCarrito() { return carrito; }


    public void setCarrito(Carrito carrito) { this.carrito = carrito; }


    public Modelo3d getModelo() { return modelo; }
    public void setModelo(Modelo3d modelo) { this.modelo = modelo; }

    public Material getMaterial() { return material; }
    public void setMaterial(Material material) { this.material = material; }



    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad =cantidad; }


    public boolean isSoportes() { return soportes; }
    public void setSoportes(boolean soportes) { this.soportes = soportes; }

    public ResolucionImpresion getResolucion() { return resolucion; }
    public void setResolucion(ResolucionImpresion resolucion) { this.resolucion =resolucion; }



    public Float getVolumenCm3() { return volumenCm3; }
    public void setVolumenCm3(Float volumenCm3) { this.volumenCm3 = volumenCm3; }



    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }




    public BigDecimal getPrecioLinea() { return precioLinea; }
    public void setPrecioLinea(BigDecimal precioLinea) { this.precioLinea= precioLinea; }

    public String getConfiguracionJson() { return configuracionJson; }
    public void setConfiguracionJson(String configuracionJson) { this.configuracionJson= configuracionJson; }



    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
