package com.jose.tfg.repository;

import com.jose.tfg.model.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {


    List<Mensaje> findByConversacion_IdOrderByTimestampAsc(Long conversacionId);

    long countByConversacion_IdAndDestinatario_IdAndLeidoFalse(Long conversacionId, Long destinatarioId);
}