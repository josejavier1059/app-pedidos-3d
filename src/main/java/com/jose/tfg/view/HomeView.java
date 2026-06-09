package com.jose.tfg.view;

import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.PageTitle;
import com.jose.tfg.layout.MainLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import jakarta.annotation.security.RolesAllowed;
import com.jose.tfg.model.EstadoIncidencia;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.IncidenciaRepository;
import com.jose.tfg.repository.MaterialRepository;
import com.jose.tfg.repository.Modelo3dRepository;
import com.jose.tfg.repository.PedidoRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import com.jose.tfg.view.componentes.PiePagina;

@Route(value = "inicio",layout = MainLayout.class)
@PageTitle("Inicio")
@RolesAllowed({"ADMINISTRADOR","EMPLEADO", "CLIENTE"})
public class HomeView extends VerticalLayout {

    private PedidoRepository pedidoRepo;

    private Modelo3dRepository modeloRepo;
    private IncidenciaRepository incidenciaRepo;
    private MaterialRepository materialRepo;

    public HomeView(PedidoRepository pedidoRepo,
                    Modelo3dRepository modeloRepo,IncidenciaRepository incidenciaRepo, MaterialRepository materialRepo) {
        this.pedidoRepo =pedidoRepo;
        this.modeloRepo = modeloRepo;
        this.incidenciaRepo=incidenciaRepo;
        this.materialRepo= materialRepo;


        addClassName("isla-pagina");
        addClassName("pagina-con-pie");
        setPadding(false);
        setSpacing(false);


        add(
                BloquesVista.titulo("Panel principal"),
                BloquesVista.subtitulo("Accesos rápidos y resumen actual de Isla3dLab.")
        );

        Object auth =SecurityContextHolder.getContext().getAuthentication().getPrincipal();



        if (auth instanceof SecurityUserDetails) {

            SecurityUserDetails detalles = (SecurityUserDetails) auth;
            Usuario usuario = detalles.getUsuario();

            switch (usuario.getRol()) {

                case CLIENTE:
                    cargarPanelCliente(usuario);
                    break;

                case EMPLEADO:
                    cargarPanelEmpleado(usuario);
                    break;

                case ADMINISTRADOR:
                    cargarPanelAdmin();
                    break;
            }

        } else {
            add(BloquesVista.tarjeta(
                    "Sesión no detectada",
                    "No se ha podido cargar la información del usuario activo."
            ));
        }
    }

    private void cargarPanelCliente(Usuario usuario) {

        Div accesos= BloquesVista.grid3(
                crearAcceso("Subir modelo", "Carga un archivo STL y prepara una pieza para imprimir.",
                        "subir-modelo",
                        "Subir modelo"),

                crearAcceso("Catálogo público",
                        "Consulta modelos disponibles para hacer un pedido.",
                        "catalogo", "Ver catálogo"),

                crearAcceso("Carrito",
                        "Revisa los modelos añadidos antes de crear el pedido.",
                        "carrito",
                        "Abrir carrito")
        );

        Long idUsuario= usuario.getId();

        List<Pedido> pedidos = pedidoRepo.findByCliente_IdOrderByFechaCreacionDesc(idUsuario);


        int pedidosActivos = 0;

        for (Pedido p : pedidos) {

            if (esPedidoActivo(p)) {
                pedidosActivos++;
            }
        }

        int modelosUsuario= modeloRepo.findByPropietarioIdAndEliminadoFalse(idUsuario).size();


        int incidenciasAbiertas =0;

        var incidencias = incidenciaRepo.findByPedido_Cliente_IdOrderByCreadoEnDesc(idUsuario);

        for (var i : incidencias) {

            if (i.getEstado() == EstadoIncidencia.ABIERTA || i.getEstado() == EstadoIncidencia.EN_PROCESO) {
                incidenciasAbiertas++;
            }
        }

        Div resumen=BloquesVista.grid3(
                BloquesVista.tarjetaEstadistica("Pedidos activos", String.valueOf(pedidosActivos), "Pedidos pendientes o en curso."),
                BloquesVista.tarjetaEstadistica("Modelos subidos", String.valueOf(modelosUsuario), "Modelos STL asociados a tu cuenta."),
                BloquesVista.tarjetaEstadistica("Incidencias abiertas", String.valueOf(incidenciasAbiertas), "Consultas o problemas sin cerrar.")
        );

        resumen.getStyle().set("margin-top", "18px");



        Div otros = BloquesVista.grid3(
                crearAcceso("Mis modelos",
                        "Consulta los modelos STL que has subido a la plataforma.",
                        "mis-modelos",
                        "Ver modelos"),

                crearAcceso("Mis pedidos",
                        "Consulta el estado de tus pedidos, pagos y envíos.",
                        "mis-pedidos",
                        "Ver pedidos"),

                crearAcceso("Incidencias",
                        "Revisa consultas o problemas relacionados con tus pedidos.",
                        "incidencias",
                        "Ver incidencias")
        );

        otros.getStyle().set("margin-top", "18px");

        add(accesos, resumen,otros);
        add(new PiePagina());
    }



    private void cargarPanelEmpleado(Usuario usuario) {


        Div accesos = BloquesVista.grid3(
                crearAcceso("Pedidos en cola",
                        "Consulta pedidos pendientes de revisar, asignar o empezar.",
                        "pedidos", "Ver pedidos"),

                crearAcceso("Mis trabajos",
                        "Revisa los pedidos que tienes asignados actualmente.", "mis-trabajos",
                        "Ver trabajos"),

                crearAcceso("Incidencias",
                        "Gestiona dudas o problemas comunicados por los usuarios.",
                        "incidencias", "Ver incidencias")
        );

        int pedidosEnCola = pedidoRepo.findByEmpleadoAsignadoIsNullOrderByFechaCreacionAsc().size();
        int pedidosAsignados= pedidoRepo.findByEmpleadoAsignado_IdOrderByFechaCreacionAsc(usuario.getId()).size();
        long materiales =materialRepo.count();


        Div resumen=BloquesVista.grid3(
                BloquesVista.tarjetaEstadistica("En cola",String.valueOf(pedidosEnCola), "Pedidos sin empleado asignado."),
                BloquesVista.tarjetaEstadistica("Asignados", String.valueOf(pedidosAsignados), "Pedidos que tienes asignados."),
                BloquesVista.tarjetaEstadistica("Materiales", String.valueOf(materiales),"Materiales registrados.")
        );


        resumen.getStyle().set("margin-top", "18px");

        Div herramientas= BloquesVista.grid3(
                crearAcceso("Materiales",
                        "Consulta los materiales disponibles y sus datos de impresión.",
                        "materiales",
                        "Ver materiales"),

                crearAcceso("Subir modelo",
                        "Añade un modelo nuevo a la plataforma.",
                        "subir-modelo",
                        "Subir modelo"),

                crearAcceso("Catálogo público",
                        "Comprueba cómo ven los usuarios los modelos publicados.",
                        "catalogo",
                        "Ver catálogo")
        );

        herramientas.getStyle().set("margin-top", "18px");

        add(accesos,resumen, herramientas);
    }


    private void cargarPanelAdmin() {

        Div accesos= BloquesVista.grid3(
                crearAcceso("Estadísticas",
                        "Consulta una vista general del funcionamiento de la aplicación.",
                        "admin-estadisticas", "Ver estadísticas"),

                crearAcceso("Pedidos",
                        "Revisa la cola de pedidos y su estado actual.", "pedidos",
                        "Ver pedidos"),

                crearAcceso("Incidencias", "Consulta incidencias abiertas por los usuarios.",
                        "incidencias",
                        "Ver incidencias")
        );



        List<Pedido> pedidos = pedidoRepo.findAll();

        int pedidosAsignados = 0;
        int pedidosActivos= 0;

        for (Pedido p : pedidos) {
            if (p.getEmpleadoAsignado() != null) {
                pedidosAsignados++;
            }

            if (esPedidoActivo(p)) {
                pedidosActivos++;
            }
        }

        long materiales=materialRepo.count();


        Div resumen =BloquesVista.grid3(
                BloquesVista.tarjetaEstadistica("Pedidos activos", String.valueOf(pedidosActivos), "Pedidos pendientes o en curso."),
                BloquesVista.tarjetaEstadistica("Pedidos asignados", String.valueOf(pedidosAsignados), "Pedidos con empleado asignado."),
                BloquesVista.tarjetaEstadistica("Materiales", String.valueOf(materiales), "Materiales registrados.")
        );

        resumen.getStyle().set("margin-top", "18px");



        Div gestion= BloquesVista.grid3(
                crearAcceso("Materiales",
                        "Gestiona materiales y datos usados para calcular los pedidos.", "materiales",
                        "Ver materiales"),

                crearAcceso("Ayuda / Chat",
                        "Revisa conversaciones de ayuda con usuarios.", "ayuda",
                        "Abrir chat"),

                crearAcceso("Subir modelo",
                        "Añade modelos nuevos a la plataforma.",
                        "subir-modelo", "Subir modelo")
        );

        gestion.getStyle().set("margin-top","18px");

        add(accesos, resumen,gestion);
    }

    private boolean esPedidoActivo(Pedido pedido) {

        if (pedido == null || pedido.getEstado() == null) {
            return false;
        }

        PedidoEstado estado = pedido.getEstado();

        if (estado == PedidoEstado.FINALIZADO) {

            return false;
        }

        if (estado == PedidoEstado.ENVIADO) {
            return false;

        }

        if (estado == PedidoEstado.CANCELADO) {
            return false;
        }

        return true;
    }

    private Div crearAcceso(String titulo, String texto, String ruta, String textoBoton) {

        Button boton= BloquesVista.botonPrincipal(textoBoton);

        boton.addClickListener(e -> {
            UI.getCurrent().navigate(ruta);
        });

        boton.getStyle().set("margin-top", "14px");

        Div caja = BloquesVista.tarjetaConContenido(titulo, texto,boton);

        return caja;
    }
}