package com.jose.tfg.view;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.UsuarioService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.annotation.security.PermitAll;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.router.PageTitle;


@Route("registro")
@PageTitle("Registrese Para Acceder a Todas Las funcionalidades")
@AnonymousAllowed
public class RegistroView extends VerticalLayout {

    public RegistroView(UsuarioService usuarioService) {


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


        registrarseBtn.addClickListener(e -> {
            if (nombre.isEmpty() || email.isEmpty() || clave.isEmpty() || calle.isEmpty() || numero.isEmpty() || cp.isEmpty() || ciudad.isEmpty()) {
                Notification.show("Por favor, rellena todos los campos obligatorios.");

                return;
            }

            try {

                boolean exito = usuarioService.registrarCliente(nombre.getValue(),email.getValue(), clave.getValue(),
                        calle.getValue(),numero.getValue(), piso.getValue(),cp.getValue(), ciudad.getValue());

                if (exito) {
                    Notification.show("Registro completado, Puedes iniciar sesión.");
                    UI.getCurrent().navigate("login");

                } else {
                    Notification.show("Ya existe una cuenta con ese correo.");
                }


            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage());

            } catch (Exception ex) {
                Notification.show("Ha ocurrido un error inesperado.");
            }

        });


        add(titulo, nombre,email,clave, calle, numero, piso, cp,ciudad, registrarseBtn);
    }
}
