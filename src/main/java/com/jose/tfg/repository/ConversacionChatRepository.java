package com.jose.tfg.repository;

import com.jose.tfg.model.ConversacionChat;
import com.jose.tfg.model.TipoConversacionChat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConversacionChatRepository extends JpaRepository<ConversacionChat, Long> {

    Optional<ConversacionChat> findByTipoAndPedido_Id(TipoConversacionChat tipo, Long pedidoId);



    Optional<ConversacionChat> findByTipoAndCliente_IdAndPedidoIsNull(TipoConversacionChat tipo,Long clienteId);

    List<ConversacionChat> findByTipoOrderByUltimaActividadDesc(TipoConversacionChat tipo);


    Optional<ConversacionChat> findById(Long id);

    List<ConversacionChat> findByTipoAndCliente_IdOrderByUltimaActividadDesc(TipoConversacionChat tipo,Long clienteId);
}