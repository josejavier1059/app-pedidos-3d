package com.jose.tfg.view;

import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.button.Button;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Usuario;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

@Route(value="perfil",layout= MainLayout.class)
@PageTitle("Mi Perfil")
@RolesAllowed({"ADMINISTRADOR","EMPLEADO", "CLIENTE"})
public class PerfilView extends VerticalLayout {

    public PerfilView() {

        addClassName("isla-pagina");
        setPadding(false);


        setSpacing(false);
        setWidthFull();

        SecurityUserDetails userDetails=(SecurityUserDetails)
                SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        Usuario usuario =userDetails.getUsuario();

        add(
                BloquesVista.titulo("Mi perfil"),
                BloquesVista.subtitulo("Consulta tus datos de usuario y modifica la información de tu cuenta.")
        );

        Div datos= crearPanelDatos(usuario);

        Div acciones = crearPanelAcciones(usuario);

        Div layout =new Div();


        layout.addClassName("perfil-layout");
        layout.add(datos, acciones);

        add(layout);
    }

    private Div crearPanelDatos(Usuario usuario) {
        Div panel =new Div();

        panel.addClassName("perfil-panel");
        Div titulo= new Div();
        titulo.setText("Datos de la cuenta");
        titulo.addClassName("perfil-panel-titulo");


        panel.add(titulo);

        panel.add(
                dato("Nombre", texto(usuario.getNombre())),
                dato("Correo electrónico", texto(usuario.getEmail())),
                dato("Dirección",texto(usuario.getDireccion())),
                datoRol(usuario)
        );


        return panel;
    }

    private Div crearPanelAcciones(Usuario usuario) {

        Div panel= new Div();
        panel.addClassName("perfil-panel");
        Div titulo = new Div();
        titulo.setText("Acciones");
        titulo.addClassName("perfil-panel-titulo");


        Div aviso = new Div();
        aviso.addClassName("perfil-aviso");
        aviso.setText("Puedes modificar tu nombre, dirección, correo o contraseña desde la pantalla de edición del perfil.");

        Button editar=BloquesVista.botonPrincipal("Editar perfil");
        editar.setWidthFull();
        editar.addClickListener(e -> UI.getCurrent().navigate("editar-perfil"));


        Button inicio = BloquesVista.botonSecundario("Volver a inicio");
        inicio.setWidthFull();
        inicio.addClickListener(e -> UI.getCurrent().navigate("inicio"));

        Div botones = new Div();
        botones.addClassName("perfil-acciones");
        botones.add(editar, inicio);

        panel.add(titulo, aviso,botones);


        return panel;
    }

    private Div dato(String nombre,String valor) {
        Div fila = new Div();
        fila.addClassName("perfil-dato");

        Span titulo =new Span(nombre);
        Span texto = new Span();
        texto.getElement().setProperty("innerHTML","<strong>" + escapar(valor) + "</strong>");

        fila.add(titulo, texto);


        return fila;
    }

    private Div datoRol(Usuario usuario) {
        Div fila= new Div();
        fila.addClassName("perfil-dato");
        Span titulo = new Span("Rol");

        Span rol = new Span(texto(usuario.getRol() != null ? usuario.getRol().name() : null));
        rol.addClassName("perfil-rol");


        fila.add(titulo,rol);

        return fila;

    }

    private String texto(String valor) {

        if (valor ==null || valor.isBlank()) {
            return "No indicado";
        }

        return valor;

    }

    private String escapar(String texto) {

        if (texto == null) {
            return "";
        }

        return texto
                .replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}