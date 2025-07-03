package com.jose.tfg.service;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.UsuarioRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

import com.jose.tfg.repository.UsuarioRepository;



@Service
public class UsuarioService {

    private UsuarioRepository baseUsuarios;

    private PasswordEncoder codificador;


    public UsuarioService(UsuarioRepository baseUsuarios,PasswordEncoder codificador) {
        this.baseUsuarios=baseUsuarios;
        this.codificador= codificador;
    }

    //busca un usuario por su email y comprueba la contraseña

    public Optional<Usuario> autenticar(String correo, String clave) {

        Optional<Usuario> resultado =baseUsuarios.findByEmail(correo);

        if (resultado.isPresent()) {
            Usuario posible=resultado.get();
            boolean coincide=codificador.matches(clave, posible.getContraseña());


            if (coincide) {
                return Optional.of(posible);
            } else {return Optional.empty();}
        }

        // no existe el usuario con ese email en este caso
        return Optional.empty();
    }






    public boolean registrarCliente(String nombre,String email, String clave,String calle, String numero,String piso,String codigoPostal, String ciudad) {

        if (clave.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres");
        }



        if (baseUsuarios.findByEmail(email.trim()).isPresent()) {
            return false;
        }


        String pisoFinal =(piso == null || piso.trim().isEmpty()) ? "-" : piso.trim();


        String direccion=calle.trim() + "/" + numero.trim() + "/" + pisoFinal + "/" + codigoPostal.trim() + "/" + ciudad.trim();

        Usuario nuevo =new Usuario();




        nuevo.setNombre(nombre.trim());

        nuevo.setEmail(email.trim());
        nuevo.setContraseña(codificador.encode(clave.trim()));
        nuevo.setDireccion(direccion);



        nuevo.setRol(com.jose.tfg.model.Rol.CLIENTE);

        baseUsuarios.save(nuevo);

        return true;
    }




    public void guardar(Usuario usuario) {

        baseUsuarios.save(usuario);

    }


    public PasswordEncoder getCodificador() {

        return codificador;
    }



    public boolean existe(String correo) {
        return baseUsuarios.existsByEmail(correo);
    }




    public Optional<Usuario> buscarPorEmail(String email) {
        return baseUsuarios.findByEmail(email.trim().toLowerCase());
    }

}
