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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import com.jose.tfg.model.Usuario;
import org.springframework.security.core.context.SecurityContextHolder;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.html.Anchor;
import com.jose.tfg.view.CatalogoPublicoView;
import com.jose.tfg.view.MisPedidosView;
import com.jose.tfg.view.PedidosColaView;
import com.jose.tfg.view.MisPedidosAsignadosView;
import com.jose.tfg.model.Rol;
import com.jose.tfg.view.IncidenciasView;
import com.jose.tfg.view.GestionMaterialesView;
@PermitAll
@PageTitle("Panel Principal")
public class MainLayout extends AppLayout {

    public MainLayout() {construirCabecera();construirMenuLateral();}

    private void construirCabecera() {
        Span titulo = new Span("TFG Impresión 3D");
        titulo.getStyle().set("font-size","1.33em").set("font-weight","bold").set("color", "#1f2e45").set("margin-left","0.9em").set("margin", "5px 0 5px 12px");


        Button logoutButton = new Button("Cerrar sesion", e -> {
            UI.getCurrent().getPage().executeJs("""
                const form= document.createElement('form');
                form.method ='POST';
                form.action='/logout';
                document.body.appendChild(form);
                form.submit();
            """);
        });



        logoutButton.getStyle().set("background-color","#c0392b").set("color","#fefefe").set("padding","6px 12px").set("border-radius", "5px").set("cursor","pointer");





        HorizontalLayout cabecera=new HorizontalLayout(new DrawerToggle(), titulo,logoutButton);




        cabecera.setWidth("100%");


        cabecera.setFlexGrow(1,titulo);


        cabecera.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);

        cabecera.setPadding(true);
        addToNavbar(cabecera);
    }

    private void construirMenuLateral() {
        VerticalLayout menu= new VerticalLayout();


        RouterLink linkInicio =new RouterLink("Inicio",HomeView.class);

        menu.add(linkInicio);

        RouterLink linkCatalogo =new RouterLink("Catálogo público",CatalogoPublicoView.class);
        menu.add(linkCatalogo);


        //muestro un menu o otro segun el roll del usuario
        Object auth=SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (auth instanceof SecurityUserDetails) {
            SecurityUserDetails detalles= (SecurityUserDetails) auth;



            Usuario usuario=detalles.getUsuario();


            switch (usuario.getRol()) {

                case ADMINISTRADOR:
                    RouterLink linkEstadisticas = new RouterLink("Estadísticas", AdminEstadisticasView.class);
                    RouterLink linkIncidenciasAdmin = new RouterLink("Incidencias", IncidenciasView.class);
                    RouterLink linkMaterialesAdmin = new RouterLink("Materiales", GestionMaterialesView.class);
                    RouterLink linkAdminChat =new RouterLink("Ayuda / Chat",ChatAdminView.class);
                    RouterLink linkAdminPerfil=new RouterLink("Mi perfil", PerfilView.class);
                    RouterLink linkAdminSubir= new RouterLink("Subir modelo",SubirModeloView.class);
                    RouterLink linkPedidosCola = new RouterLink("Pedidos (cola)", PedidosColaView.class);
                    RouterLink linkMisTrabajos =new RouterLink("Mis pedidos asignados", MisPedidosAsignadosView.class);

                    menu.add(linkEstadisticas, linkIncidenciasAdmin, linkMaterialesAdmin, linkAdminPerfil, linkAdminSubir, linkPedidosCola, linkMisTrabajos, linkAdminChat);
                    break;

                case EMPLEADO:
                    RouterLink linkEmpleadoPerfil =new RouterLink("Mi perfil", PerfilView.class);
                    RouterLink linkEmpleadoSubir= new RouterLink("Subir modelo", SubirModeloView.class);
                    RouterLink linkPedidosColaEmp = new RouterLink("Pedidos (cola)", PedidosColaView.class);
                    RouterLink linkMisTrabajosEmp= new RouterLink("Mis pedidos asignados", MisPedidosAsignadosView.class);
                    RouterLink linkIncidenciasEmp = new RouterLink("Incidencias", IncidenciasView.class);
                    RouterLink linkMaterialesEmp = new RouterLink("Materiales", GestionMaterialesView.class);
                    menu.add(linkIncidenciasEmp, linkMaterialesEmp, linkEmpleadoPerfil, linkEmpleadoSubir, linkPedidosColaEmp, linkMisTrabajosEmp);
                    break;

                case CLIENTE:
                    RouterLink linkClientePerfil= new RouterLink("Mi perfil", PerfilView.class);
                    RouterLink linkClienteSubir= new RouterLink("Subir modelo", SubirModeloView.class);
                    RouterLink linkMisModelos= new RouterLink("Mis modelos", MisModelosView.class);
                    RouterLink linkCarrito = new RouterLink("Carrito", CarritoView.class);
                    RouterLink linkMisPedidos = new RouterLink("Mis pedidos", MisPedidosView.class);
                    RouterLink linkAyudaCliente = new RouterLink("Ayuda", ChatAdminView.class);
                    RouterLink linkMisIncidencias = new RouterLink("Mis incidencias", IncidenciasView.class);
                    menu.add(linkMisIncidencias,linkClientePerfil,linkClienteSubir, linkMisModelos, linkCarrito, linkMisPedidos, linkAyudaCliente);
                    break;
            }
        } else {
            //si por algun casual alguien accede sin estar autentificado --> cambia despues a uno menos basico
            menu.add(new Span("Error, no hay usuario activo"));
        }





        menu.setSpacing(false);

        menu.setPadding(true);


        menu.getStyle().set("margin-top", "14px");



        addToDrawer(menu);
    }
}
