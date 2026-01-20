package com.jose.tfg.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="material")
public class Material {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;


    private String tipo;



    private String color;

    @Column(name="stock_gramos")
    private Float stockGramos;



    @Column(name="precio_por_cm3")
    private BigDecimal precioPorCm3;


    public Long getId() { return id; }


    public String getTipo() { return tipo; }


    public void setTipo(String tipo) { this.tipo=tipo; }

    public String getColor() { return color; }

    public void setColor(String color) { this.color =color; }

    public Float getStockGramos() { return stockGramos; }


    public void setStockGramos(Float stockGramos) { this.stockGramos= stockGramos; }

    public BigDecimal getPrecioPorCm3() { return precioPorCm3; }

    public void setPrecioPorCm3(BigDecimal precioPorCm3) { this.precioPorCm3=precioPorCm3; }
}
