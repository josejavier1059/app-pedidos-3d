package com.jose.tfg.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.Rol;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);


    Optional<Usuario> findFirstByRol(Rol rol);
}