package com.jose.tfg.layout;
import com.jose.tfg.view.HomeView;
import com.jose.tfg.view.PerfilView;
import com.jose.tfg.view.ChatAdminView;
import com.jose.tfg.view.SubirModeloView;
import com.jose.tfg.view.MisModelosView;
import com.jose.tfg.view.CarritoView;
import com.jose.tfg.view.AdminEstadisticasView;
import com.vaadin.flow.component.UI;
import jakarta.annotation.security.PermitAll;
import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import com.jose.tfg.model.Usuario;
import org.springframework.security.core.context.SecurityContextHolder;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.jose.tfg.view.CatalogoPublicoView;
import com.jose.tfg.view.MisPedidosView;
import com.jose.tfg.view.PedidosColaView;
import com.jose.tfg.view.MisPedidosAsignadosView;
import com.jose.tfg.view.IncidenciasView;
import com.jose.tfg.view.GestionMaterialesView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;




@PermitAll
@PageTitle("Isla3dLab")
public class MainLayout extends AppLayout {

    public MainLayout() {
        construirCabecera();
        construirMenuLateral();
    }

    private void construirCabecera() {
        DrawerToggle botonMenu= new DrawerToggle();

        Span titulo=new Span();

        titulo.getElement().setProperty("innerHTML", "Isla<span>3d</span>Lab");
        titulo.addClassName("nombre-app");

        Button botonSalir = new Button("Cerrar sesión", e -> {
            UI.getCurrent().getPage().executeJs("""
                const form= document.createElement('form');
                form.method ='POST';
                form.action= '/logout';
                document.body.appendChild(form);
                form.submit();
            """);
        });

        botonSalir.addClassName("boton-salir");

        HorizontalLayout accesosRapidos = new HorizontalLayout();
        accesosRapidos.addClassName("cabecera-accesos");
        accesosRapidos.setSpacing(true);
        accesosRapidos.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);

        if (esCliente()) {

            Button botonCarrito =new Button("Carrito", e -> UI.getCurrent().navigate("carrito"));
            botonCarrito.addClassName("boton-cabecera");



            Button botonPerfil = new Button("Perfil",e -> UI.getCurrent().navigate("perfil"));
            botonPerfil.addClassName("boton-cabecera");

            accesosRapidos.add(botonCarrito, botonPerfil);

        }

        accesosRapidos.add(botonSalir);

        HorizontalLayout cabecera=new HorizontalLayout(botonMenu, titulo, accesosRapidos);
        cabecera.addClassName("cabecera-principal");
        cabecera.setWidthFull();
        cabecera.setFlexGrow(1, titulo);
        cabecera.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        cabecera.setPadding(true);

        addToNavbar(cabecera);
    }




    private void construirMenuLateral() {
        VerticalLayout menu= new VerticalLayout();
        menu.addClassName("menu-lateral");
        menu.setSpacing(false);
        menu.setPadding(false);

        menu.add(crearMarcaMenu());

        menu.add(
                tituloSeccion("General"),
                new RouterLink("Inicio",HomeView.class),
                new RouterLink("Catálogo público", CatalogoPublicoView.class)
        );

        Object auth=SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (auth instanceof SecurityUserDetails) {
            SecurityUserDetails detalles= (SecurityUserDetails) auth;
            Usuario usuario=detalles.getUsuario();

            switch (usuario.getRol()) {

                case ADMINISTRADOR:
                    menu.add(
                            tituloSeccion("Administración"),
                            new RouterLink("Estadísticas",AdminEstadisticasView.class),
                            new RouterLink("Pedidos en cola", PedidosColaView.class),
                            new RouterLink("Mis trabajos", MisPedidosAsignadosView.class),
                            new RouterLink("Incidencias", IncidenciasView.class),
                            new RouterLink("Materiales", GestionMaterialesView.class),
                            new RouterLink("Ayuda / Chat", ChatAdminView.class),
                            new RouterLink("Mi perfil", PerfilView.class),
                            new RouterLink("Subir modelo",SubirModeloView.class)
                    );
                    break;

                case EMPLEADO:
                    menu.add(
                            tituloSeccion("Trabajo"),
                            new RouterLink("Pedidos en cola",PedidosColaView.class),
                            new RouterLink("Mis trabajos", MisPedidosAsignadosView.class),
                            new RouterLink("Incidencias",IncidenciasView.class),
                            new RouterLink("Materiales", GestionMaterialesView.class),
                            new RouterLink("Mi perfil", PerfilView.class),
                            new RouterLink("Subir modelo", SubirModeloView.class)
                    );
                    break;

                case CLIENTE:
                    menu.add(
                            tituloSeccion("Cliente"),
                            new RouterLink("Mi perfil", PerfilView.class),
                            new RouterLink("Subir modelo",SubirModeloView.class),
                            new RouterLink("Mis modelos", MisModelosView.class),
                            new RouterLink("Carrito", CarritoView.class),
                            new RouterLink("Mis pedidos", MisPedidosView.class),
                            new RouterLink("Mis incidencias", IncidenciasView.class),
                            new RouterLink("Ayuda", ChatAdminView.class)
                    );
                    break;
            }

        } else {
            menu.add(new Span("No hay usuario activo"));
        }

        addToDrawer(menu);
    }

    private Div crearMarcaMenu() {

        Div caja =new Div();
        caja.addClassName("marca-menu");

        Div logo = new Div();
        logo.setText("3D");
        logo.addClassName("logo-menu");



        Div textos=new Div();

        Div titulo = new Div();
        titulo.setText("Isla3dLab");
        titulo.addClassName("titulo-menu");

        Div subtitulo= new Div();
        subtitulo.setText("Impresión 3D online");
        subtitulo.addClassName("subtitulo-menu");

        textos.add(titulo,subtitulo);
        caja.add(logo, textos);

        return caja;

    }



    private Span tituloSeccion(String texto) {
        Span titulo= new Span(texto);
        titulo.addClassName("titulo-seccion-menu");
        return titulo;
    }



    private boolean esCliente() {

        Object auth =SecurityContextHolder.getContext().getAuthentication().getPrincipal();


        if (auth instanceof SecurityUserDetails) {
            SecurityUserDetails detalles = (SecurityUserDetails) auth;
            Usuario usuario= detalles.getUsuario();
            return usuario != null && usuario.getRol() == com.jose.tfg.model.Rol.CLIENTE;
        }

        return false;
    }
}