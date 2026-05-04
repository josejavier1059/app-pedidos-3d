package com.jose.tfg.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conversacion_chat")
public class ConversacionChat {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;


    @Enumerated(EnumType.STRING)
    @Column(nullable= false)
    private TipoConversacionChat tipo;



    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoConversacionChat estado = EstadoConversacionChat.ABIERTA;


    @ManyToOne
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id")
    private Usuario cliente;


    @ManyToOne
    @JoinColumn(name= "empleado_id")
    private Usuario empleado;

    @ManyToOne
    @JoinColumn(name = "admin_id")
    private Usuario admin;



    @Column(name ="creado_en")
    private LocalDateTime creadoEn;

    @Column(name = "ultima_actividad")
    private LocalDateTime ultimaActividad;



    public ConversacionChat() { }

    @PrePersist
    public void antesDeGuardar() {
        if (creadoEn == null) creadoEn= LocalDateTime.now();
        if (ultimaActividad == null) ultimaActividad =LocalDateTime.now();
    }



    public Long getId() { return id; }

    public TipoConversacionChat getTipo() { return tipo; }
    public void setTipo(TipoConversacionChat tipo) { 
        this.tipo= tipo; 
    }



    public EstadoConversacionChat getEstado() { return estado; }
    public void setEstado(EstadoConversacionChat estado) {
        this.estado=estado; 
    }


    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido= pedido; }


    public Usuario getCliente() { return cliente; }
    public void setCliente(Usuario cliente) { this.cliente =cliente; }

    public Usuario getEmpleado() { return empleado; }

    public void setEmpleado(Usuario empleado) { 
        this.empleado = empleado; 
    }


    public Usuario getAdmin() { return admin; }
    public void setAdmin(Usuario admin) { this.admin= admin; }



    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { 
        this.creadoEn =creadoEn; 
    }

    public LocalDateTime getUltimaActividad() { return ultimaActividad; }
    public void setUltimaActividad(LocalDateTime ultimaActividad) { 
        this.ultimaActividad = ultimaActividad; 
    }
}