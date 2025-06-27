package com.jose.tfg.security;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;




@Service
public class UserDetailsServiceImpl implements UserDetailsService {



    private final UsuarioRepository usuarioRepository;


    public UserDetailsServiceImpl(UsuarioRepository usuarioRepository) {
        this.usuarioRepository =usuarioRepository;

    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario=usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("No hay usuario asociado a esa direccion de correo"));


        return new SecurityUserDetails(usuario);
    }
}
