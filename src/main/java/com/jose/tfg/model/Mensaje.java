package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mensaje")
public class Mensaje {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "remitente_id")
    private Usuario remitente;



    @ManyToOne(optional = false)
    @JoinColumn(name = "destinatario_id")
    private Usuario destinatario;

    @ManyToOne
    @JoinColumn(name = "conversacion_id")
    private ConversacionChat conversacion;


    @ManyToOne
    @JoinColumn(name="pedido_id")
    private Pedido pedido;

    @Column(nullable = false, columnDefinition = "text")
    private String contenido;

    @Column(name="timestamp")
    private LocalDateTime timestamp;


    @Column(name = "leido")
    private boolean leido;

    public Mensaje() { }

    @PrePersist
    public void antesDeGuardar() {
        if (timestamp == null) timestamp = LocalDateTime.now();
    }




    public Long getId() { return id; }

    public Usuario getRemitente() { return remitente; }
    public void setRemitente(Usuario remitente) { this.remitente =remitente; }


    public Usuario getDestinatario() { return destinatario; }
    public void setDestinatario(Usuario destinatario) { this.destinatario= destinatario;}

    public ConversacionChat getConversacion() { return conversacion;}
    public void setConversacion(ConversacionChat conversacion) { this.conversacion=conversacion; }



    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }

    public String getContenido() { return contenido; }
    public void setContenido(String contenido) { this.contenido =contenido; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }





    public boolean isLeido() { return leido; }
    public void setLeido(boolean leido) { this.leido=leido;}
}