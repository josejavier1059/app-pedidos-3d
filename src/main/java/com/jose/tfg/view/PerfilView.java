package com.jose.tfg.view;

import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Usuario;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

@Route(value="perfil",layout= MainLayout.class)
@PageTitle("Mi Perfil")
@RolesAllowed({"ADMINISTRADOR","EMPLEADO", "CLIENTE"})
public class PerfilView extends VerticalLayout {

    public PerfilView() {
        setPadding(true);

        setSpacing(true);





        SecurityUserDetails userDetails=(SecurityUserDetails)
                SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        Usuario usuario =userDetails.getUsuario();



        var botonEditar = new Button("Editar perfil", e -> getUI().ifPresent(ui -> ui.navigate("editar-perfil")));
        var botonInicio = new Button("Volver a inicio", e -> getUI().ifPresent(ui -> ui.navigate("inicio")));



        add(
                new H2("Mi Perfil"),
                new Paragraph("Nombre:"+ usuario.getNombre()),
                new Paragraph("Email: "+ usuario.getEmail()),
                new Paragraph("Dirección: "+ usuario.getDireccion()),
                new Paragraph("Rol:"+ usuario.getRol()),
                botonEditar,botonInicio
        );
    }
}



