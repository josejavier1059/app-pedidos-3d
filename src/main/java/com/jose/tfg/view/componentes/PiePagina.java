package com.jose.tfg.view.componentes;
import com.jose.tfg.view.CatalogoPublicoView;
import com.jose.tfg.view.ChatAdminView;
import com.jose.tfg.view.LandingView;
import com.jose.tfg.view.LoginView;
import com.jose.tfg.view.RegistroView;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;



public class PiePagina extends Footer {

    public PiePagina() {
        addClassName("pie-pagina");

        add(
                crearMarca(),
                crearColumna("Navegación",
                        link("Inicio",LandingView.class),
                        link("Catálogo",CatalogoPublicoView.class),
                        link("Iniciar sesión", LoginView.class),
                        link("Crear cuenta", RegistroView.class),
                        link("Ayuda",ChatAdminView.class)
                ),
                crearColumna("Servicios",
                        texto("Modelos STL"),
                        texto("Cálculo de costes"),
                        texto("Gestión de pedidos"),
                        texto("Seguimiento de envíos"),
                        texto("Soporte e incidencias")
                ),
                crearColumna("Información",
                        textoLegal("Aviso legal"),
                        textoLegal("Privacidad"),
                        textoLegal("Condiciones de uso"),
                        textoLegal("Contacto")
                ),
                crearBase()
        );
    }



    private com.vaadin.flow.component.html.Div crearMarca() {
        com.vaadin.flow.component.html.Div caja =new com.vaadin.flow.component.html.Div();
        caja.addClassName("pie-marca");
        Span logo =new Span("Isla3dLab");
        logo.addClassName("pie-logo");
        Span texto = new Span("Plataforma para gestionar pedidos de impresión 3D, modelos STL, materiales, costes y seguimiento.");
        texto.addClassName("pie-texto");
        caja.add(logo,texto);
        return caja;
    }





    private com.vaadin.flow.component.html.Div crearColumna(String titulo, com.vaadin.flow.component.Component... elementos) {
        com.vaadin.flow.component.html.Div columna =new com.vaadin.flow.component.html.Div();
        
        columna.addClassName("pie-columna");

        Span cabecera =new Span(titulo);
        cabecera.addClassName("pie-titulo");

        columna.add(cabecera);

        columna.add(elementos);
        return columna;
    }



    private RouterLink link(String texto,Class<? extends com.vaadin.flow.component.Component> vista) {
        RouterLink link=new RouterLink(texto, vista);
        link.addClassName("pie-link");
        return link;
    }





    private Span texto(String texto) {
        Span span =new Span(texto);
        span.addClassName("pie-item");
        return span;
    }



    private Span textoLegal(String texto) {
        Span span =new Span(texto);
        span.addClassNames("pie-item","pie-legal");
        return span;
    }



    private com.vaadin.flow.component.html.Div crearBase() {
        com.vaadin.flow.component.html.Div base =new com.vaadin.flow.component.html.Div();
        base.addClassName("pie-base");
        base.add(new Span("© 2026 Isla3dLab. Plataforma de impresión 3D online."));
        return base;
    }
}
