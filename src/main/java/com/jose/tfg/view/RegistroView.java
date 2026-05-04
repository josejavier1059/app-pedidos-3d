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
import jakarta.annotation.security.PermitAll;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.router.PageTitle;


@Route("registro")
@PageTitle("Registrese Para Acceder a Todas Las funcionalidades")
@AnonymousAllowed
public class RegistroView extends VerticalLayout {

    public RegistroView(UsuarioService usuarioService, VerificacionService verificacionService) {


        setSizeFull();

        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 titulo = new H1("Crear nueva cuenta");

        TextField nombre =new TextField("Nombre completo");

        EmailField email=new EmailField("Correo electrónico");


        PasswordField clave=new PasswordField("Contraseña");

        TextField calle = new TextField("Calle");


        TextField numero=new TextField("Número");

        TextField piso =new TextField("Piso (opcional)");
        TextField cp=new TextField("Código postal");


        TextField ciudad =new TextField("Ciudad");

        Button registrarseBtn =new Button("Registrarse");
        Button volverLoginBtn = new Button("Ya tengo cuenta", e -> UI.getCurrent().navigate("login"));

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

            String pisoFinal=(piso.isEmpty()|| piso.getValue().trim().isBlank()) ? "-" : piso.getValue().trim();

            String direccion =calle.getValue().trim() + "/" + numero.getValue().trim() + "/"+ pisoFinal + "/" + cp.getValue().trim() + "/" + ciudad.getValue().trim();


            var sesion = VaadinSession.getCurrent();
            sesion.setAttribute("nombre", nombre.getValue().trim());

            sesion.setAttribute("email",correo);
            sesion.setAttribute("clave", clave.getValue().trim());

            sesion.setAttribute("direccion",direccion);

            Notification.show("Te hemos enviado un código al correo. No recargues esta página hasta confirmarlo", 50000, Notification.Position.MIDDLE);

            verificacionService.generarTemporal(correo, com.jose.tfg.model.TipoVerificacion.CORREO,correo);


            UI.getCurrent().navigate("confirmar-registro");

        });


        add(titulo, nombre,email,clave, calle, numero, piso, cp,ciudad, registrarseBtn, volverLoginBtn);
    }
}
