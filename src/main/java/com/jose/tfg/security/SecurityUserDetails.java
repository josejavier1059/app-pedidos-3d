package com.jose.tfg.security;
import java.util.Collection;
import java.util.Collections;
import com.jose.tfg.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;







public class SecurityUserDetails implements UserDetails {

    private Usuario elUsuario;

    public SecurityUserDetails(Usuario elUsuario) {

        this.elUsuario=elUsuario;


    }



    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(() -> "ROLE_" + elUsuario.getRol().name());
    }






    @Override
    public String getPassword() {

        return elUsuario.getContraseña();
    }




    @Override
    public String getUsername() {

        return elUsuario.getEmail();

    }



    @Override
    public boolean isAccountNonExpired() {return true;
    }



    @Override
    public boolean isAccountNonLocked() {
        return true;
    }


    @Override
    public boolean isCredentialsNonExpired() {return true;
    }



    @Override
    public boolean isEnabled() {return true;}


    public Usuario getUsuario() {
        return elUsuario;
    }
}
