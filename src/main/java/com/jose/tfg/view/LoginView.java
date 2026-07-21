package com.jose.tfg.view;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
@Route("login")
@PageTitle("Acceso")
@PermitAll
public class LoginView extends VerticalLayout implements BeforeEnterObserver{



    public LoginView() {





        addClassName("auth-pagina");
        setAlignItems(Alignment.CENTER);
        setSizeFull();
        setJustifyContentMode(JustifyContentMode.CENTER);

        Div tarjeta = new Div();
        tarjeta.addClassName("auth-card");

        Div marca =new Div();
        marca.setText("Isla3D Lab");
        marca.addClassName("auth-marca");

        H1 titulo =new H1("Panel de acceso");
        titulo.addClassName("auth-titulo");

        Span subtitulo =new Span("Entra para gestionar tus modelos, pedidos e impresiones 3D.");
        subtitulo.addClassName("auth-subtitulo");

        LoginForm formularioAcceso= new LoginForm();
        formularioAcceso.addClassName("auth-login-form");


        LoginI18n textoTraducido= crearTextosLogin();
        formularioAcceso.setI18n(textoTraducido);

        Button crearCuenta = new Button("Crear cuenta", e -> UI.getCurrent().navigate("registro"));
        crearCuenta.addClassName("auth-boton-secundario");
        crearCuenta.setWidthFull();

        formularioAcceso.setAction("login");

        formularioAcceso.addForgotPasswordListener(event -> {

            UI.getCurrent().navigate("recuperar-clave");
        });

        tarjeta.add(marca,titulo,subtitulo,formularioAcceso, crearCuenta);

        Div ayuda =new Div();
        ayuda.addClassName("auth-ayuda");
        ayuda.setText("Isla3dLab · Plataforma de pedidos de impresión 3D");

        add(tarjeta,ayuda);

        getElement().executeJs("""
        window.addEventListener(
            'pageshow',
            function(event) {

                if (event.persisted) {
                    window.location.reload();
                }
            },
            { once: true }
        );
        """);

    }




    @Override
    public void beforeEnter(
            BeforeEnterEvent event
    ) {

        Authentication autenticacion=
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        boolean yaAutenticado= autenticacion != null&& autenticacion.isAuthenticated()&& !(autenticacion instanceof AnonymousAuthenticationToken);

        if (yaAutenticado) {
            event.rerouteTo("inicio");
        }
    }

    private LoginI18n crearTextosLogin() {
        LoginI18n loginTraducido = LoginI18n.createDefault();

        // Cabecera
        LoginI18n.Header cabecera= new LoginI18n.Header();
        cabecera.setTitle("Inicio de sesión");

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
