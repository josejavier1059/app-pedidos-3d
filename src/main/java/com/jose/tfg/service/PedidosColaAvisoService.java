package com.jose.tfg.service;

import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;



@Service
public class PedidosColaAvisoService {

    private final PedidoService pedidoService;
    private final UsuarioRepository usuarioRepo;
    private final EmailService emailService;
    private final long recordatorioMs;

    public PedidosColaAvisoService(PedidoService pedidoService,UsuarioRepository usuarioRepo,
            EmailService emailService,
            @Value("${pedidos.cola.recordatorio-ms:86400000}")
            long recordatorioMs){
        this.pedidoService= pedidoService;
        this.usuarioRepo=usuarioRepo;
        this.emailService =emailService;
        this.recordatorioMs=recordatorioMs;

    }

    @Scheduled(fixedDelayString="${pedidos.cola.comprobacion-ms:300000}",
            initialDelayString="${pedidos.cola.aviso-inicial-ms:120000}")
    public void avisarSiHayPedidosEnCola() {

        List<Pedido> pedidos=pedidoService.listarSinAsignarPagados();

        if (pedidos.isEmpty()){
            return;

        }

        LocalDateTime ahora=LocalDateTime.now();


        long intervaloSeguro=Math.max(recordatorioMs,60000);


        LocalDateTime limiteRecordatorio =ahora.minus(Duration.ofMillis(intervaloSeguro));

        boolean hayPedidosNuevos=pedidos.stream()
                        .anyMatch(pedido -> pedido.getFechaUltimoAvisoCola()== null);



        boolean hayRecordatorioPendiente=pedidos.stream().anyMatch(
                                pedido -> {
                                    LocalDateTime ultimoAviso=pedido.getFechaUltimoAvisoCola();
                                    return ultimoAviso != null
                                            && !ultimoAviso.isAfter(
                                            limiteRecordatorio
                                    );
                                        }
                                                );

        if (!hayPedidosNuevos && !hayRecordatorioPendiente){
            return;
        }


        List<Usuario> destinatarios=usuarioRepo.findByRolIn(List.of(Rol.EMPLEADO,Rol.ADMINISTRADOR));


        int enviosCorrectos =0;



        for (Usuario usuario : destinatarios) {

            if (usuario.getEmail() == null || usuario.getEmail().isBlank()){continue;}

            try {
                emailService.enviarPedidosEnCola(
                        usuario.getEmail(),pedidos,hayPedidosNuevos);
                enviosCorrectos++;


            } catch (Exception ex) {

                System.out.println(
                        "No se pudo enviar aviso de cola a "
                                + usuario.getEmail()
                                + ": "
                                + ex.getMessage()
                );
            }
        }

        if (enviosCorrectos== 0) {
            return;
        }


        List<Long> pedidoIds= pedidos.stream().map(Pedido::getId).toList();

        pedidoService.marcarAvisoColaEnviado(pedidoIds,ahora);
        
    }
}