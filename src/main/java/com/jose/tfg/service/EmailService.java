package com.jose.tfg.service;
import com.jose.tfg.model.TipoVerificacion;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.mail.SimpleMailMessage;





@Service
public class EmailService {


    private final JavaMailSender sender;



    public EmailService(JavaMailSender sender) {

        this.sender=sender;


    }

    public void enviar(String destino, TipoVerificacion tipo, String codigo) {
        SimpleMailMessage mensaje =new SimpleMailMessage();


        mensaje.setTo(destino);

        mensaje.setSubject("Codigo de verificación");

        mensaje.setText("Tu código para confirmar el cambio de " + tipo.name().toLowerCase() + " es: " + codigo);
        sender.send(mensaje);
    }




}
