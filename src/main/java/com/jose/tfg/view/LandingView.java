package com.jose.tfg.view;
import jakarta.annotation.security.PermitAll;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;


@Route("")
@PageTitle("Bienvenido a TFG Impresión 3D")
@AnonymousAllowed
public class LandingView extends VerticalLayout {

    public LandingView() {



        setSizeFull();


        setAlignItems(Alignment.CENTER);


        setJustifyContentMode(JustifyContentMode.CENTER);




        H1 titulo=new H1("TFG Impresión 3D");




        Button loginBtn =new Button("Iniciar sesión", e -> UI.getCurrent().navigate("login"));
        Button registroBtn= new Button("Registrarse", e -> UI.getCurrent().navigate("registro"));




        loginBtn.getStyle().set("margin","16px");
        registroBtn.getStyle().set("margin","16px");




        add(titulo,loginBtn,registroBtn);
    }
}
