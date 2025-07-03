package com.jose.tfg.view;

import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.service.UsuarioService;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;



import java.util.Optional;






@Route("recuperar-clave")
@PageTitle("Recuperar contraseña")
@AnonymousAllowed
public class RecuperarClaveView extends VerticalLayout {



    private final VerificacionService verificacionService;

    private final UsuarioService usuarioService;


    private EmailField campoEmail;

    private TextField campoCodigo;
    private PasswordField nuevaClave;


    private PasswordField repetirClave;

    private Button botonEnviarCodigo;
    private Button botonConfirmar;


    private Optional<Usuario> usuarioObjetivo= Optional.empty();



    public RecuperarClaveView(VerificacionService verificacionService,UsuarioService usuarioService) {
        this.verificacionService= verificacionService;

        this.usuarioService =usuarioService;

        setSpacing(true);

        setPadding(true);

        setAlignItems(Alignment.CENTER);



        add(new H1("Recuperar contraseña"));


        construirPrimeraParte();

    }

    private void construirPrimeraParte() {
        campoEmail =new EmailField("Introduce tu correo");


        botonEnviarCodigo=new Button("Enviar código");

        botonEnviarCodigo.addClickListener(evento -> {

            String correo =campoEmail.getValue().trim().toLowerCase();

            Optional<Usuario> posible=usuarioService.buscarPorEmail(correo);


            if (posible.isEmpty())
            {
                Notification.show("No existe ninguna cuenta con ese correo.");
                return;
            }

            usuarioObjetivo= posible;


            verificacionService.generar(posible.get(), TipoVerificacion.CLAVE,"recuperacion", correo);

            Notification.show("Te hemos enviado un código al correo.");

            construirSegundaParte();
        });

        add(campoEmail,botonEnviarCodigo);
    }


    private void construirSegundaParte() {
        campoCodigo = new TextField("Código recibido");

        nuevaClave =new PasswordField("Nueva contraseña");


        repetirClave= new PasswordField("Repetir nueva contraseña");
        botonConfirmar= new Button("Confirmar cambio");


        botonConfirmar.addClickListener(e -> {
            String codigo =campoCodigo.getValue().trim();

            String clave1 =nuevaClave.getValue().trim();
            String clave2= repetirClave.getValue().trim();

            if (usuarioObjetivo.isEmpty())
            {
                Notification.show("Error interno. Vuelve a intentarlo.");

                UI.getCurrent().navigate("recuperar-clave");
                return;
            }

            if (!verificacionService.verificar(usuarioObjetivo.get(),TipoVerificacion.CLAVE, codigo))
            {
                Notification.show("Código incorrecto o caducado.");
                return;
            }

            if (clave1.length() < 6) {

                Notification.show("La contraseña debe tener al menos 6 caracteres.");
                return;
            }

            if (!clave1.equals(clave2)) {

                Notification.show("Las contraseñas no coinciden.");
                return;

            }

            usuarioObjetivo.get().setContraseña(usuarioService.getCodificador().encode(clave1));

            usuarioService.guardar(usuarioObjetivo.get());

            verificacionService.eliminarCodigo(usuarioObjetivo.get(),TipoVerificacion.CLAVE);


            Notification.show("Contraseña actualizada.Ya puedes iniciar sesión.");

            UI.getCurrent().navigate("login");

        });


        add(campoCodigo,nuevaClave,repetirClave, botonConfirmar);
    }
}
