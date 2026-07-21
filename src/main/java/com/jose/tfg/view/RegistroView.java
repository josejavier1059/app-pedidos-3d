package com.jose.tfg.view;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.UsuarioService;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.jose.tfg.service.DireccionService;

@Route("registro")
@PageTitle("Registro")
@AnonymousAllowed
public class RegistroView extends VerticalLayout {

    public RegistroView(UsuarioService usuarioService, VerificacionService verificacionService,DireccionService direccionService){


        setSizeFull();

        addClassName("auth-pagina");

        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        Div tarjeta =new Div();
        tarjeta.addClassName("auth-card");
        tarjeta.addClassName("auth-card-ancha");

        H1 titulo = new H1("Crear nueva cuenta");
        titulo.addClassName("auth-titulo");

        Span subtitulo =new Span("Completa tus datos para poder subir modelos y realizar pedidos.");
        subtitulo.addClassName("auth-subtitulo");

        TextField nombre =new TextField("Nombre completo");

        EmailField email=new EmailField("Correo electrónico");


        PasswordField clave=new PasswordField("Contraseña");

        TextField calle = new TextField("Calle");


        TextField numero=new TextField("Número");

        TextField piso =new TextField("Piso (opcional)");
        TextField cp=new TextField("Código postal");


        TextField ciudad =new TextField("Ciudad");

        nombre.setWidthFull();
        email.setWidthFull();
        clave.setWidthFull();
        calle.setWidthFull();
        numero.setWidthFull();
        piso.setWidthFull();
        cp.setWidthFull();
        ciudad.setWidthFull();


        calle.setMaxLength(80);
        numero.setMaxLength(15);
        piso.setMaxLength(20);
        cp.setMaxLength(5);
        ciudad.setMaxLength(50);

        Div datosCuenta =new Div();
        datosCuenta.addClassName("auth-form-grid");
        datosCuenta.add(nombre,email,clave);

        Div direccion = new Div();
        direccion.addClassName("auth-form-grid");
        direccion.add(calle,numero,piso,cp,ciudad);

        Button registrarseBtn =new Button("Registrarse");
        registrarseBtn.getElement().getThemeList().add("primary");

        Button volverLoginBtn = new Button("Ya tengo cuenta", e -> UI.getCurrent().navigate("login"));
        volverLoginBtn.getElement().getThemeList().add("secondary");

        Div acciones =new Div();
        acciones.addClassName("auth-acciones");
        acciones.add(registrarseBtn,volverLoginBtn);

        registrarseBtn.addClickListener(evento -> {
            if (nombre.isEmpty() || email.isEmpty() || clave.isEmpty() || calle.isEmpty() || numero.isEmpty() || cp.isEmpty() || ciudad.isEmpty()) {
                Notification.show("Por favor, rellena todos los campos obligatorios");

                return;
            }

            if (clave.getValue().trim().length() < 6) {
                Notification.show("La contraseña debe tener al menos 6 caracteres");
                return;
            }

            String correo = email.getValue().trim();

            if (usuarioService.existe(correo))
            {
                Notification.show("Ese correo ya está registrado");
                return;
            }


            String direccionFinal;

            try {

                direccionFinal=direccionService.construirDireccionPerfil(
                                calle.getValue(),numero.getValue(),
                                piso.getValue(),cp.getValue(),ciudad.getValue()
                        );

            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage());
                return;
            }

            var sesion = VaadinSession.getCurrent();
            sesion.setAttribute("nombre", nombre.getValue().trim());

            sesion.setAttribute("email",correo);
            sesion.setAttribute("clave", clave.getValue().trim());

            sesion.setAttribute("direccion",direccionFinal);

            Notification.show("Te hemos enviado un código al correo.", 2500, Notification.Position.BOTTOM_START);

            verificacionService.generarTemporal(correo, com.jose.tfg.model.TipoVerificacion.CORREO,correo);


            UI.getCurrent().navigate("confirmar-registro");

        });


        Div separador =new Div();
        separador.addClassName("auth-separador");
        separador.setText("Datos de acceso y dirección de entrega");

        tarjeta.add(titulo,subtitulo,separador,datosCuenta,direccion,acciones);
        add(tarjeta);
    }
}
