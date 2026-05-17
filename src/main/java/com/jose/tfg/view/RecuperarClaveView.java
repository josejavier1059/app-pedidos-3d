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
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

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

    private Div segundaParte;

    private Optional<Usuario> usuarioObjetivo= Optional.empty();



    public RecuperarClaveView(VerificacionService verificacionService,UsuarioService usuarioService) {
        this.verificacionService= verificacionService;

        this.usuarioService =usuarioService;

        addClassName("auth-pagina");
        setSpacing(false);

        setPadding(false);

        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setSizeFull();


        Div tarjeta =new Div();
        tarjeta.addClassName("auth-card");

        H1 titulo =new H1("Recuperar contraseña");
        titulo.addClassName("auth-titulo");

        Span subtitulo =new Span("Te enviaremos un código para crear una contraseña nueva.");
        subtitulo.addClassName("auth-subtitulo");

        tarjeta.add(titulo,subtitulo,construirPrimeraParte());

        segundaParte = new Div();
        segundaParte.addClassName("auth-bloque-oculto");
        tarjeta.add(segundaParte);

        Button volverLogin =new Button("Volver al login", e -> UI.getCurrent().navigate("login"));
        volverLogin.getElement().getThemeList().add("secondary");
        volverLogin.setWidthFull();

        tarjeta.add(volverLogin);

        add(tarjeta);

    }

    private Div construirPrimeraParte() {
        Div bloque =new Div();
        bloque.addClassName("auth-bloque-form");

        campoEmail =new EmailField("Introduce tu correo");
        campoEmail.setWidthFull();


        botonEnviarCodigo=new Button("Enviar código");
        botonEnviarCodigo.getElement().getThemeList().add("primary");
        botonEnviarCodigo.setWidthFull();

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

        bloque.add(campoEmail,botonEnviarCodigo);
        return bloque;
    }


    private void construirSegundaParte() {
        segundaParte.removeAll();
        segundaParte.removeClassName("auth-bloque-oculto");
        segundaParte.addClassName("auth-bloque-form");

        Div aviso =new Div();
        aviso.addClassName("auth-aviso");
        aviso.setText("Revisa el correo e introduce el código antes de que caduque.");

        campoCodigo = new TextField("Código recibido");
        campoCodigo.setWidthFull();

        nuevaClave =new PasswordField("Nueva contraseña");
        nuevaClave.setWidthFull();


        repetirClave= new PasswordField("Repetir nueva contraseña");
        repetirClave.setWidthFull();

        botonConfirmar= new Button("Confirmar cambio");
        botonConfirmar.getElement().getThemeList().add("primary");
        botonConfirmar.setWidthFull();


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


        segundaParte.add(aviso,campoCodigo,nuevaClave,repetirClave, botonConfirmar);
    }
}
