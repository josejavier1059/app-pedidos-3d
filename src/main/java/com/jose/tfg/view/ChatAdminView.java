package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import jakarta.annotation.security.PermitAll;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.PageTitle;





@Route(value ="ayuda", layout= MainLayout.class)
@PageTitle("Ayuda")
@PermitAll
public class ChatAdminView extends VerticalLayout {
    public ChatAdminView() {

        add(new Paragraph("Bienvenido Al centro de ayuda, recuerda responder a los clientes con respeto"));
    }
}
