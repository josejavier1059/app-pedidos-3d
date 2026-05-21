package com.jose.tfg.view;
import com.jose.tfg.view.componentes.PiePagina;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;


@Route("")
@PageTitle("Isla3dLab")
@AnonymousAllowed
public class LandingView extends VerticalLayout {

    public LandingView() {

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        addClassName("landing-pagina");

        add(
                crearBarraSuperior(),crearHero(),
                crearConfianza(),
                crearComoFunciona(),crearBloqueFotos(),crearPreviewPlataforma(),
                crearRoles(),crearCatalogo(),
                crearCierre(),
                new PiePagina()
        );
    }



    private Div crearBarraSuperior() {

        Div barra =new Div();

        barra.addClassName("landing-topbar");

        Div marca =new Div();
        marca.setText("Isla3dLab");
        marca.addClassName("landing-logo");

        HorizontalLayout acciones =new HorizontalLayout();
        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.addClassName("landing-topbar-acciones");

        Button catalogo =botonPlano("Catálogo","catalogo");

        Button login =botonPlano("Iniciar sesión", "login");
        Button registro =botonPrincipal("Crear cuenta", "registro");

        acciones.add(catalogo,login,registro);
        barra.add(marca,acciones);

        return barra;
    }



    private Div crearHero() {

        Div hero =new Div();

        hero.addClassName("landing-hero");

        Div texto =new Div();
        texto.addClassName("landing-hero-texto");

        Span badge =new Span("Impresión 3D online");
        badge.addClassName("landing-badge");

        H1 titulo =new H1("Convierte tus modelos 3D en piezas reales");
        titulo.addClassName("landing-titulo");


        Span subtitulo =new Span("Isla3dLab te permite subir archivos STL, elegir material, calcular el coste de impresión y seguir tu pedido desde una única plataforma.");
        subtitulo.addClassName("landing-subtitulo");

        HorizontalLayout acciones=new HorizontalLayout();
        acciones.setPadding(false);

        acciones.setSpacing(true);
        acciones.addClassName("landing-acciones");
        acciones.add(
                botonPrincipal("Subir mi modelo","registro"),
                botonSecundario("Ver catálogo", "catalogo"),
                botonPlano("Iniciar sesión", "login")
        );


        Span nota =new Span("Para subir modelos y crear pedidos necesitarás una cuenta. Así podremos guardar tus archivos, pedidos y mensajes.");
        nota.addClassName("landing-nota");

        texto.add(badge,titulo,subtitulo,acciones,nota);
        Div imagen =bloqueImagen("hero-impresion-3d.jpg", "landing-hero-imagen");
        imagen.add(crearMiniPedido());

        hero.add(texto,imagen);
        return hero;

    }



    private Div crearMiniPedido() {
        Div pedido =new Div();
        pedido.addClassName("landing-mini-pedido");


        pedido.add(
                miniLinea("Modelo", "soporte_motor.stl"),
                miniLinea("Material","PETG negro"),
                miniLinea("Estado", "Imprimiendo"),
                miniLinea("Coste", "18,40 €")
        );

        return pedido;
    }



    private Div miniLinea(String etiqueta,String valor) {

        Div linea=new Div();

        linea.addClassName("landing-mini-linea");

        Span e =new Span(etiqueta);
        e.addClassName("landing-mini-etiqueta");

        Span v =new Span(valor);
        v.addClassName("landing-mini-valor");

        linea.add(e,v);
        return linea;
    }



    private Div crearConfianza() {
        Div caja=new Div();

        caja.addClassName("landing-confianza");



        caja.add(
                chipConfianza("Presupuesto automático"),
                chipConfianza("Modelos STL"),
                chipConfianza("Seguimiento del pedido"),
                chipConfianza("Soporte integrado")
        );

        return caja;
    }



    private Span chipConfianza(String texto) {
        Span chip=new Span(texto);
        chip.addClassName("landing-chip");
        return chip;
    }



    private Div crearComoFunciona() {
        Div seccion =seccion("Cómo funciona","Un flujo sencillo para pasar de un archivo STL a un pedido controlado desde la web.");

        Div pasos =new Div();
        pasos.addClassName("landing-pasos");

        pasos.add(
                paso("1","Crea tu cuenta", "Guarda tus modelos, pedidos y mensajes de soporte."),
                paso("2", "Sube tu STL", "Prepara el archivo y revisa su información antes del pedido."),
                paso("3","Configura la impresión","Elige material, color, resolución y soportes."),
                paso("4", "Revisa el coste","Consulta el cálculo estimado antes de confirmar."),
                paso("5", "Sigue el pedido", "Controla estados, incidencias y envío desde la plataforma.")
        );

        Span aviso =new Span("La subida de modelos y la creación de pedidos requieren iniciar sesión.");
        
        aviso.addClassName("landing-aviso");

        seccion.add(pasos,aviso);

        return seccion;
    }



    private Div paso(String numero,String titulo,String texto) {
        Div caja =new Div();
        caja.addClassName("landing-paso");

        Span n =new Span(numero);
        n.addClassName("landing-paso-numero");

        H3 h =new H3(titulo);
        h.addClassName("landing-card-titulo");

        Span p =new Span(texto);
        p.addClassName("landing-card-texto");

        caja.add(n,h,p);
        return caja;
    }



    private Div crearBloqueFotos() {
        Div seccion =seccion("Todo el proceso en una sola plataforma", "Desde la gestión del modelo hasta el seguimiento del pedido.");
        Div grid =new Div();
        grid.addClassName("landing-fotos-grid");
        grid.add(fotoCard("landing-modelo-stl.jpg", "Gestiona tus modelos STL", "Sube modelos, revisa sus datos y prepara cada pieza antes de convertirla en pedido."));
        grid.add(fotoCard("landing-materiales.jpg", "Elige material y acabado", "Configura material, color, resolución y soportes según las necesidades de la pieza."));
        grid.add(fotoCard("landing-seguimiento.jpg", "Sigue el estado del pedido", "Consulta el avance del trabajo, revisa incidencias y localiza el envío desde la web."));

        seccion.add(grid);
        return seccion;
    }



    private Div fotoCard(String archivo,String titulo,String texto) {
        Div card =new Div();
        card.addClassName("landing-foto-card");
        Div imagen =bloqueImagen(archivo,"landing-foto");

        Div cuerpo =new Div();
        cuerpo.addClassName("landing-foto-cuerpo");

        H3 h =new H3(titulo);
        h.addClassName("landing-card-titulo");
        Span p =new Span(texto);
        p.addClassName("landing-card-texto");

        cuerpo.add(h,p);
        card.add(imagen,cuerpo);
        return card;
    }



    private Div crearPreviewPlataforma() {
        Div seccion =new Div();
        seccion.addClassNames("landing-seccion", "landing-preview");
        Div texto = new Div();

        texto.addClassName("landing-preview-texto");

        Span badge =new Span("Vista previa");
        badge.addClassName("landing-badge");


        H2 titulo =new H2("Una plataforma pensada para pedidos reales");
        titulo.addClassName("landing-seccion-titulo");

        Span sub =new Span("Isla3dLab centraliza modelos, costes, estados, incidencias y seguimiento de envíos para no pierdaS el control de tu pedido.");
        sub.addClassName("landing-seccion-texto");

        texto.add(badge,titulo,sub);
        Div panel =bloqueImagen("landing-dashboard.png", "landing-dashboard");
        panel.add(crearPanelDemo());
        seccion.add(texto,panel);
        return seccion;
    }



    private Div crearPanelDemo() {
        Div panel =new Div();

        panel.addClassName("landing-panel-demo");

        panel.add(
                miniLinea("Pedido","#124"),
                miniLinea("Modelo", "pieza_soporte.stl"),
                miniLinea("Material", "PLA azul"),
                miniLinea("Estado","Listo para imprimir")
        );


        return panel;
    }



    private Div crearRoles() {

        Div seccion=seccion("Pensado para clientes y gestión interna", "La aplicación separa la experiencia del cliente de las herramientas de trabajo del equipo.");

        Div roles =new Div();
        roles.addClassName("landing-roles");

        roles.add(
                rol("Clientes", "Subida de modelos", "Historial de pedidos", "Chat de ayuda", "Seguimiento de envío"),
                rol("Equipo interno", "Gestión de pedidos", "Control de materiales", "Etiquetas de envío", "Estadísticas")
        );
        Div foto =bloqueImagen("landing-equipo.jpg", "landing-roles-foto");
        seccion.add(roles,foto);
        return seccion;
    }



    private Div rol(String titulo,String... items) {
        Div caja =new Div();
        caja.addClassName("landing-rol-card");
        H3 h =new H3(titulo);
        h.addClassName("landing-card-titulo");
        caja.add(h);

        for (String item : items) {
            Span span=new Span(item);
            span.addClassName("landing-rol-item");
            caja.add(span);
        }


        return caja;
    }



    private Div crearCatalogo() {
        Div seccion =new Div();
        seccion.addClassNames("landing-seccion", "landing-catalogo");
        Div texto =new Div();
        texto.addClassName("landing-catalogo-texto");
        H2 titulo =new H2("Explora modelos públicos");
        titulo.addClassName("landing-seccion-titulo");

        Span sub =new Span("Consulta ejemplos y modelos disponibles antes de crear tu cuenta. Para configurar pedidos o subir modelos, tendrás que iniciar sesión.");
        sub.addClassName("landing-seccion-texto");

        Button boton =botonPrincipal("Ver catálogo", "catalogo");

        texto.add(titulo,sub,boton);
        Div foto=bloqueImagen("landing-catalogo.jpg", "landing-catalogo-foto");

        seccion.add(texto,foto);
        return seccion;
    }



    private Div crearCierre() {
        Div cierre =new Div();
        cierre.addClassName("landing-cta-final");

        H2 titulo =new H2("¿Tienes una pieza en mente?");
        titulo.addClassName("landing-cta-titulo");

        Span texto =new Span("Crea tu cuenta en Isla3dLab y empieza a preparar tu primer pedido de impresión 3D.");
        texto.addClassName("landing-cta-texto");

        HorizontalLayout acciones =new HorizontalLayout();
        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.addClassName("landing-acciones");
        acciones.add(botonPrincipal("Crear cuenta", "registro"),botonSecundario("Iniciar sesión", "login"));

        cierre.add(titulo, texto,acciones);
        return cierre;
    }



    private Div seccion(String titulo,String texto) {
        Div seccion =new Div();
        seccion.addClassName("landing-seccion");

        H2 h =new H2(titulo);
        h.addClassName("landing-seccion-titulo");

        Span p =new Span(texto);
        p.addClassName("landing-seccion-texto");

        seccion.add(h,p);
        return seccion;
    }



    private Div bloqueImagen(String archivo,String clase) {
        Div foto =new Div();
        foto.addClassName(clase);
        foto.addClassName("landing-img-box");
        foto.getStyle().set("background-image", "linear-gradient(135deg, rgba(15,23,42,0.20), rgba(37,99,235,0.12)), url('/themes/isla3dlab/img/landing/" + archivo + "')");

        Span nombre =new Span(archivo);
        nombre.addClassName("landing-img-nombre");
        foto.add(nombre);
        return foto;
    }



    private Button botonPrincipal(String texto,String ruta) {
        Button boton =new Button(texto, e -> UI.getCurrent().navigate(ruta));
        boton.getElement().getThemeList().add("primary");
        boton.addClassName("landing-boton");
        return boton;
    }



    private Button botonSecundario(String texto,String ruta) {
        Button boton =new Button(texto, e -> UI.getCurrent().navigate(ruta));
        boton.getElement().getThemeList().add("secondary");
        boton.addClassName("landing-boton");
        return boton;
    }



    private Button botonPlano(String texto,String ruta) {
        Button boton =new Button(texto, e -> UI.getCurrent().navigate(ruta));
        boton.getElement().getThemeList().add("tertiary");
        boton.addClassName("landing-boton-plano");
        return boton;
    }
}
