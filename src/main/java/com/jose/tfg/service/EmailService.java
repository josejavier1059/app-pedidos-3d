package com.jose.tfg.service;

import com.jose.tfg.model.TipoVerificacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;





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