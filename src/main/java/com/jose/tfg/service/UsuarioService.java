package com.jose.tfg.service;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.UsuarioRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;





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

    //guarda un nuevo usuario aplicando encriptación(aun no probado CUIDADO)
    public void registrarUsuario(Usuario nuevo) {

        String cifrada =codificador.encode(nuevo.getContraseña());

        nuevo.setContraseña(cifrada);



        baseUsuarios.save(nuevo);

        System.out.println(" Nuevo usuario registrado:   "+ nuevo.getEmail());
    }
}
