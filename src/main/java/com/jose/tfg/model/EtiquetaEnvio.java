package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="etiqueta_envio")
public class EtiquetaEnvio {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;


    @OneToOne(optional=false)
    @JoinColumn(name="pedido_id",unique=true)
    private Pedido pedido;



    @Column(name="nombre_destinatario", length=100)
    private String nombreDestinatario;

    @Column(name="direccion_entrega", columnDefinition="text")
    private String direccionEntrega;


    @Column(name="codigo_postal", length=20)
    private String codigoPostal;

    @Column(name="ciudad", length=50)
    private String ciudad;

    @Column(name="provincia", length=80)
    private String provincia;



    @Column(name="codigo_seguimiento", length=100)
    private String codigoSeguimiento;

    @Column(name="url_pdf", length=255)
    private String urlPdf;

    @Column(name="modo_test", nullable=false)
    private boolean modoTest = true;



    @Column(name="shippo_shipment_id", length=80)
    private String shippoShipmentId;

    @Column(name="shippo_transaction_id", length=80)
    private String shippoTransactionId;

    @Column(name="creado_en")
    private LocalDateTime creadoEn;


    @Column(name="peso_kg")
    private Double pesoKg;

    @Column(name="largo_cm")
    private Double largoCm;


    @Column(name="ancho_cm")
    private Double anchoCm;

    @Column(name="alto_cm")
    private Double altoCm;


    public EtiquetaEnvio() {}

    public Long getId() { return id; }

    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { 
        this.pedido = pedido; 
    }

    public String getNombreDestinatario() { return nombreDestinatario; }
    public void setNombreDestinatario(String nombreDestinatario) { this.nombreDestinatario= nombreDestinatario; }

    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String direccionEntrega) { 
        
    this.direccionEntrega = direccionEntrega; 
    }

    public String getCodigoPostal() { return codigoPostal; }
    public void setCodigoPostal(String codigoPostal) { this.codigoPostal = codigoPostal;}

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }


    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia =provincia;}

    public String getCodigoSeguimiento() { return codigoSeguimiento; }
    public void setCodigoSeguimiento(String codigoSeguimiento) { this.codigoSeguimiento = codigoSeguimiento; }


    public String getUrlPdf() { return urlPdf; }
    public void setUrlPdf(String urlPdf) { this.urlPdf = urlPdf; }

    public boolean isModoTest() { return modoTest; }
    public void setModoTest(boolean modoTest) { 
        this.modoTest = modoTest; 
    }

    public String getShippoShipmentId() { return shippoShipmentId; }
    public void setShippoShipmentId(String shippoShipmentId) { this.shippoShipmentId = shippoShipmentId; }

    public String getShippoTransactionId() { return shippoTransactionId; }
    public void setShippoTransactionId(String shippoTransactionId) { this.shippoTransactionId=shippoTransactionId; }


    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn= creadoEn; }

    public Double getPesoKg() { return pesoKg; }
    public void setPesoKg(Double pesoKg) { this.pesoKg = pesoKg;}

    public Double getLargoCm() { return largoCm; }
    public void setLargoCm(Double largoCm) { this.largoCm = largoCm;}



    public Double getAnchoCm() { return anchoCm; }
    public void setAnchoCm(Double anchoCm) { this.anchoCm =anchoCm; }

    public Double getAltoCm() { return altoCm; }
    public void setAltoCm(Double altoCm) { this.altoCm = altoCm; }
}