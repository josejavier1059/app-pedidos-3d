package com.jose.tfg.repository;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VerificacionEmail;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jose.tfg.model.TipoVerificacion;
import java.util.Optional;

public interface VerificacionEmailRepository extends JpaRepository<VerificacionEmail, Long> {

    Optional<VerificacionEmail> findTopByUsuarioAndTipoOrderByExpiracionDesc(Usuario usuario,TipoVerificacion tipo);


    Optional<VerificacionEmail> findByUsuarioAndCodigoAndTipo(Usuario usuario,String codigo,TipoVerificacion tipo);

}
