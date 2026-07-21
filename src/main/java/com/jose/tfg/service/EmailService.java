package com.jose.tfg.service;

import com.jose.tfg.model.TipoVerificacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import com.jose.tfg.model.Pedido;
import java.time.format.DateTimeFormatter;
import java.util.List;




@Service
public class EmailService {

    private final JavaMailSender sender;

    @Value("${app.mail.from}")
    private String correoOrigen;


    public EmailService(JavaMailSender sender) {
        this.sender=sender;
    }

    public void enviar(String destino, TipoVerificacion tipo, String codigo) {
        SimpleMailMessage mensaje =new SimpleMailMessage();

        mensaje.setFrom(correoOrigen);
        mensaje.setTo(destino);
        mensaje.setSubject("Isla3dLab | Código de verificación");

        mensaje.setText(
                "Hola,\n\n" +
                        "Hemos recibido una solicitud para confirmar " + nombreTipo(tipo) + ".\n\n" +
                        "Tu código de verificación es: " + codigo + "\n\n" +
                        "Este código caduca en 10 minutos.\n" +
                        "Si no has solicitado este cambio, puedes ignorar este correo.\n\n" +
                        "Un saludo,\n" +
                        "Isla3dLab"
        );

        sender.send(mensaje);
    }

    public void enviarCambioEstadoPedido(String destino, Long pedidoId, String estado) {
        SimpleMailMessage mensaje = new SimpleMailMessage();

        mensaje.setFrom(correoOrigen);
        mensaje.setTo(destino);
        mensaje.setSubject("Isla3dLab | Actualización de tu pedido #" + pedidoId);

        mensaje.setText(
                "Hola,\n\n" +
                        "Te informamos de que tu pedido #" + pedidoId + " ha cambiado de estado.\n\n" +
                        "Nuevo estado: " + estado + "\n\n" +
                        "Puedes entrar en tu cuenta para revisar el detalle del pedido, el historial y cualquier mensaje asociado.\n\n" +
                        "Gracias por confiar en nosotros.\n\n" +
                        "Un saludo,\n" +
                        "Equipo de Isla3dLab"
        );

        sender.send(mensaje);
    }

    public void enviarNuevoMensajeChat(String destino, String asunto, String texto) {
        SimpleMailMessage mensaje = new SimpleMailMessage();

        mensaje.setFrom(correoOrigen);
        mensaje.setTo(destino);
        mensaje.setSubject("Isla3dLab | " + asunto);

        mensaje.setText(
                "Hola,\n\n" +
                        texto + "\n\n" +
                        "Puedes acceder a la aplicación para responder desde tu panel.\n\n" +
                        "Este correo es informativo; por favor, no respondas directamente a este mensaje.\n\n" +
                        "Un saludo,\n" +
                        "Equipo de Isla3dLab"
        );

        sender.send(mensaje);
    }


    public void enviarPedidosEnCola(String destino,List<Pedido> pedidos,boolean hayPedidosNuevos) {

        if (pedidos ==null|| pedidos.isEmpty()) {


            return;

        }

        DateTimeFormatter formato=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        StringBuilder texto=new StringBuilder();


        texto.append("Hola,\n\n");


        if (hayPedidosNuevos) {

            texto.append(
                    "Hay nuevos pedidos pagados sin asignar.\n\n"
            );

        } else {

            texto.append("Este es el recordatorio diario de pedidos pagados sin asignar.\n\n");
        }

        texto.append(
                "Actualmente hay "
        );


        texto.append(
                pedidos.size()
        );

        texto.append(
                " pedido(s) en la cola.\n\n"
        );

        for (Pedido pedido : pedidos) {

            texto.append("- Pedido #");

            texto.append(pedido.getId());
            if (pedido.getFechaCreacion() != null) {
                texto.append(" | ");
                texto.append(pedido.getFechaCreacion().format(formato));
            }

            if (pedido.getCliente() != null
                    && pedido.getCliente().getNombre() != null) {
                texto.append(" | ");
                texto.append(pedido.getCliente().getNombre());
            }


            texto.append("\n");
        }

        texto.append(
                "\nEntra en Pedidos en cola para revisar los modelos " +
                        "y asignarte un pedido.\n\n");

        texto.append("Un saludo,\nEquipo de Isla3dLab");

        SimpleMailMessage mensaje=new SimpleMailMessage();

        mensaje.setFrom(
                correoOrigen
        );

        mensaje.setTo(
                destino
        );

        mensaje.setSubject(hayPedidosNuevos ? "Isla3dLab | Nuevos pedidos en cola" : "Isla3dLab | Recordatorio de pedidos en cola"
        );

        mensaje.setText(texto.toString());

        sender.send(mensaje);
    }


    private String nombreTipo(TipoVerificacion tipo) {
        if (tipo == null) {
            return "la operación solicitada";
        }

        switch (tipo) {
            case CORREO:
                return "el cambio de correo electrónico";
            case CLAVE:
                return "el cambio de contraseña";
            default:
                return "la operación solicitada";
        }
    }
}