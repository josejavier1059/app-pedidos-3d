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


    public void actualizarNombre(Usuario usuario, String nuevoNombre) {


        if (usuario == null) {
            throw new IllegalArgumentException("Usuario no válido");
        }


        String nombreLimpio =limpiarTexto(nuevoNombre);


        if (!nombreValido(nombreLimpio)) {
            throw new IllegalArgumentException("Introduce un nombre válido (mínimo 2 caracteres y sin símbolos raros)");
        }


        usuario.setNombre(nombreLimpio);
        baseUsuarios.save(usuario);

    }




    public void actualizarDireccion(Usuario usuario, String nuevaDireccion) {

        if (usuario == null) {
            throw new IllegalArgumentException("Usuario no valido");
        }

        String direccionLimpia=limpiarTexto(nuevaDireccion);


        if (!direccionValida(direccionLimpia)) {
            throw new IllegalArgumentException("Introduce una direccion valida y suficientemente completa");
        }


        usuario.setDireccion(direccionLimpia);

        baseUsuarios.save(usuario);
    }

    private String limpiarTexto(String texto) {

        if (texto == null) {
            return "";
        }

        return texto.trim().replaceAll("\\s+", " ");

    }





    private boolean nombreValido(String nombre) {


        if (nombre.isBlank()) return false;

        if (nombre.length() < 2) return false;
        if (nombre.length() > 80) return false;

        boolean tieneLetra= nombre.matches(".*[A-Za-zÁÉÍÓÚáéíóúÑñÜü].*");
        if (!tieneLetra) return false;

        boolean formatoPermitido=nombre.matches("[A-Za-zÁÉÍÓÚáéíóúÑñÜü0-9' .\\-]+");
        if (!formatoPermitido) return false;


        return true;
    }




    private boolean direccionValida(String direccion) {


        if (direccion.isBlank()) return false;
        if (direccion.length() < 8) return false;
        if (direccion.length() > 180) return false;


        boolean tieneLetra= direccion.matches(".*[A-Za-zÁÉÍÓÚáéíóúÑñÜü].*");
        if (!tieneLetra) return false;

        boolean tieneNumero=direccion.matches(".*\\d.*");
        if (!tieneNumero) return false;

        return true;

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