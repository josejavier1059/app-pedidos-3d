package com.jose.tfg.repository;
import com.jose.tfg.model.EdicionBorrador;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;



public interface EdicionBorradorRepository extends JpaRepository<EdicionBorrador, Long> {

    Optional<EdicionBorrador> findByUsuarioIdAndModeloId(Long usuarioId,Long modeloId);

}
