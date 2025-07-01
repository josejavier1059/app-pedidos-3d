package com.jose.tfg.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;



@Entity
@Table(name="verificacion_email")
public class VerificacionEmail {



    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional= false)
    @JoinColumn(name ="id_usuario")
    private Usuario usuario;



    private String codigo;




    private LocalDateTime expiracion;



    @Enumerated(EnumType.STRING)
    private TipoVerificacion tipo;



    private String nuevoValor;

    public Long getId() {return id;}

    public Usuario getUsuario() {
        return usuario;

    }

    public void setUsuario(Usuario usuario) {

        this.usuario =usuario;
    }

    public String getCodigo() {

        return codigo;

    }

    public void setCodigo(String codigo) {

        this.codigo= codigo;
    }

    public LocalDateTime getExpiracion() {return expiracion;}

    public void setExpiracion(LocalDateTime expiracion) {this.expiracion= expiracion;
    }

    public TipoVerificacion getTipo() {

        return tipo;

    }

    public void setTipo(TipoVerificacion tipo) {
        this.tipo=tipo;

    }

    public String getNuevoValor() {
        return nuevoValor;
    }

    public void setNuevoValor(String nuevoValor) {

        this.nuevoValor=nuevoValor;

    }
}
