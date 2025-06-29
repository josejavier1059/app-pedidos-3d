package com.jose.tfg.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.annotation.security.PermitAll;


@Route("publico") // El permitall funciona????????????????
@AnonymousAllowed
public class PublicoView extends VerticalLayout {
    public PublicoView() {
        add(new H1("Vista pública"));
    }
}
