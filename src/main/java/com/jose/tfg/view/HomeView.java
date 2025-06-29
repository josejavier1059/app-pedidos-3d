package com.jose.tfg.view;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.PageTitle;
import com.jose.tfg.layout.MainLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;


@Route(value = "inicio",layout = MainLayout.class)
@PageTitle("Inicio")
@RolesAllowed({"ADMINISTRADOR","EMPLEADO", "CLIENTE"})
public class HomeView extends VerticalLayout {
    public HomeView() {
        add(new H2("Inicio"));
    }
}
