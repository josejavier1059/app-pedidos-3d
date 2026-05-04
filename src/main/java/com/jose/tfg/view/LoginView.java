package com.jose.tfg.view;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;




@Route("login")
@PermitAll
public class LoginView extends VerticalLayout {



    public LoginView() {





        H1 titulo =new H1("Panel de acceso - TFG Impresión 3D"); // pongo una foto despues

        LoginForm formularioAcceso= new LoginForm();
        LoginI18n textoTraducido=crearTextosLogin();
        formularioAcceso.setI18n(textoTraducido);

        Button crearCuenta = new Button("Crear cuenta", e -> UI.getCurrent().navigate("registro"));

        formularioAcceso.setAction("login");

        formularioAcceso.addForgotPasswordListener(event -> {

            UI.getCurrent().navigate("recuperar-clave");
        });

        setAlignItems(Alignment.CENTER);
        setSizeFull();
        setJustifyContentMode(JustifyContentMode.CENTER);
        add(titulo);
        add(formularioAcceso, crearCuenta);
    }

    // crea traducciones del formulario

    private LoginI18n crearTextosLogin() {
        LoginI18n loginTraducido = LoginI18n.createDefault();

        // Cabecera
        LoginI18n.Header cabecera= new LoginI18n.Header();
        cabecera.setTitle("Inicio de Sesión");

        cabecera.setDescription("Introduce tus credenciales para continuar");


        loginTraducido.setHeader(cabecera);

        // Campos
        LoginI18n.Form formulario =loginTraducido.getForm();

        formulario.setTitle("Acceso");


        formulario.setUsername("Correo electrónico");
        formulario.setPassword("Contraseña");

        formulario.setSubmit("Entrar");
        formulario.setForgotPassword("¿Has olvidado tu contraseña?");

        //error
        LoginI18n.ErrorMessage error = loginTraducido.getErrorMessage();
        error.setTitle("Credenciales inválidas");
        error.setMessage("El correo o la contraseña no son correctos. Inténtalo otra vez.");
        loginTraducido.setErrorMessage(error);

        return loginTraducido;
    }
}

