package com.jose.tfg.view;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.PageTitle;
import com.jose.tfg.layout.MainLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import jakarta.annotation.security.PermitAll;




@Route(value = "",layout = MainLayout.class)
@PageTitle("Inicio")
@PermitAll
public class HomeView extends VerticalLayout {
    public HomeView() {
        add(new H2("Inicio"));
    }
}
