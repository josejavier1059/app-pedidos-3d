package com.jose.tfg.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name= "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;


    @NotBlank
    private String nombre;



    @NotBlank
    @Email
    @Column(unique = true)
    private String email;


    @NotBlank
    private String contraseña;



    private String direccion;



    @Enumerated(EnumType.STRING)
    private Rol rol;

    public Usuario() {}



    public Long getId() {return id; }
    public void setId(Long id) { this.id =id; }


    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre= nombre; }



    public String getEmail() { return email; }
    public void setEmail(String email) { this.email=email; }

    public String getContraseña() { return contraseña; }
    public void setContraseña(String contraseña) { this.contraseña =contraseña; }


    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion=direccion; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol =rol; }
}
