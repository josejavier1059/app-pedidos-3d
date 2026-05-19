package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Material;
import com.jose.tfg.service.MaterialService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.shared.Registration;
import jakarta.annotation.security.RolesAllowed;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;



@Route(value = "materiales",layout =MainLayout.class)
@PageTitle("Materiales")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class GestionMaterialesView extends VerticalLayout {

    private final MaterialService materialService;
    private final Div contenedorMateriales= new Div();
    private final Map<Long, TarjetaMaterial> tarjetas = new HashMap<>();
    private Registration pollMateriales;

    public GestionMaterialesView(MaterialService materialService) {
        this.materialService =materialService;

        setPadding(false);

        setSpacing(false);
        setWidthFull();
        addClassName("isla-pagina");


        Span ayuda = BloquesVista.subtitulo("Ajusta el stock y el precio de los materiales disponibles para los pedidos.");


        Button refrescar = BloquesVista.botonSecundario("Refrescar");
        refrescar.addClickListener(e -> cargarTarjetas());


        HorizontalLayout cabecera =new HorizontalLayout(BloquesVista.titulo("Gestión de materiales"), refrescar);
        cabecera.setWidthFull();

        cabecera.expand(cabecera.getComponentAt(0));
        cabecera.setAlignItems(Alignment.CENTER);
        cabecera.addClassName("admin-cabecera");


        Div resumen = new Div();

        resumen.addClassName("admin-materiales-resumen");
        resumen.add(
                BloquesVista.tarjeta("Stock", "Control manual en gramos para cada material."),
                BloquesVista.tarjeta("Precio", "Precio por cm³ usado en los cálculos del pedido.")
        );


        contenedorMateriales.addClassName("materiales-tarjetas");


        add(cabecera, ayuda,resumen,contenedorMateriales);

        cargarTarjetas();

    }





    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        attachEvent.getUI().setPollInterval(5000);

        pollMateriales = attachEvent.getUI().addPollListener(e -> refrescarDatosTarjetas());
    }




    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (pollMateriales != null) 
        {
            pollMateriales.remove();
            pollMateriales =null;
        }

        detachEvent.getUI().setPollInterval(-1);
        super.onDetach(detachEvent);
    }




    private void cargarTarjetas() {

        List<Material> materiales= materialService.listarOrdenados();

        tarjetas.clear();
        contenedorMateriales.removeAll();

        if (materiales == null || materiales.isEmpty()) {
            Div vacio =new Div();
            vacio.addClassName("materiales-vacio");
            vacio.add(new Span("Todavía no hay materiales registrados."));
            contenedorMateriales.add(vacio);
            return;
        }


        for (Material m : materiales) {
            TarjetaMaterial tarjeta =new TarjetaMaterial(m);
            tarjetas.put(m.getId(), tarjeta);
            contenedorMateriales.add(tarjeta.caja);
        }

    }



    private void refrescarDatosTarjetas() {
        List<Material> materiales= materialService.listarOrdenados();

        for (Material m : materiales) {
            TarjetaMaterial tarjeta = tarjetas.get(m.getId());

            if (tarjeta == null) {
                cargarTarjetas();
                return;
            }

            if (!tarjeta.editando) {
                tarjeta.actualizarDatos(m);
            }

        }
    }



    private String nombreMaterial(Material m) {
        String tipo = m.getTipo() != null ? m.getTipo() : "Material";
        String color = m.getColor() != null ? m.getColor() : "Sin color";
        return tipo + " - " + color;
    }



    private String nombreFoto(Material m) {
        return "material-" + m.getId() + ".jpg";
    }



    private String rutaFoto(Material m) {
        return "themes/isla3dlab/img/materiales/" + nombreFoto(m);
    }

    private String textoStock(Material m) {
        if (m.getStockGramos() == null) {
            return "0 g";
        }

        return m.getStockGramos() + " g";
    }



    private String textoPrecio(Material m) {
        if (m.getPrecioPorCm3() == null) {
            return "-";
        }

        return m.getPrecioPorCm3().setScale(2, RoundingMode.HALF_UP) + " €/cm³";
    }



    private class TarjetaMaterial {

        private final Div caja;
        private final Span stockActual;
        private final Span precioActual;
        private final Span actualizado;
        private final NumberField gramos;
        private final BigDecimalField precio;
        private boolean editando = false;

        private TarjetaMaterial(Material m) {
            caja =new Div();
            caja.addClassName("material-card");


            Div foto =new Div();
            foto.addClassName("material-foto");
            foto.getStyle().set("background-image", "linear-gradient(rgba(15,23,42,0.12), rgba(15,23,42,0.28)), url('" + rutaFoto(m) + "')");

            Span etiquetaFoto =new Span(nombreFoto(m));
            etiquetaFoto.addClassName("material-foto-nombre");

            Span notaFoto =new Span("imagen del material");
            notaFoto.addClassName("material-foto-nota");

            foto.add(etiquetaFoto, notaFoto);


            Div contenido =new Div();
            contenido.addClassName("material-contenido");

            Span id =new Span("#" + m.getId());
            id.addClassName("material-id");

            H3 titulo =new H3(nombreMaterial(m));
            titulo.addClassName("material-titulo");

            Span subtitulo =new Span("Material disponible para pedidos de impresión 3D.");
            subtitulo.addClassName("material-subtitulo");


            Div datos =new Div();
            datos.addClassName("material-datos");

            stockActual =new Span(textoStock(m));

            precioActual =new Span(textoPrecio(m));
            actualizado =new Span("Actualizado automáticamente");

            datos.add(
                    lineaDato("Stock actual", stockActual),
                    lineaDato("Precio actual", precioActual),
                    lineaDato("Estado", actualizado)
            );


            gramos = new NumberField("Nuevo stock (g)");
            gramos.setWidthFull();
            gramos.setStep(1);
            gramos.setMin(0);
            gramos.setValue(m.getStockGramos() != null ? Double.valueOf(m.getStockGramos()) : 0d);
            gramos.addValueChangeListener(e -> {
                if (e.isFromClient()) {
                    marcarEditando();
                }
            });


            precio =new BigDecimalField("Nuevo precio €/cm³");


            precio.setWidthFull();
            precio.setValue(m.getPrecioPorCm3() != null ? m.getPrecioPorCm3().setScale(2, RoundingMode.HALF_UP) : null);
            precio.addValueChangeListener(e -> {
                if (e.isFromClient()) {
                    marcarEditando();
                }
            });


            Div campos =new Div();
            campos.addClassName("material-form");
            campos.add(gramos, precio);


            Button sumar100= BloquesVista.botonSecundario("+100 g");
            sumar100.addClickListener(e -> {
                marcarEditando();
                double actual = gramos.getValue() != null ? gramos.getValue() : 0d;
                gramos.setValue(actual + 100d);
            });


            Button restar100 =BloquesVista.botonSecundario("-100 g");
            restar100.addClickListener(e -> {
                marcarEditando();
                double actual =gramos.getValue() != null ? gramos.getValue() : 0d;
                gramos.setValue(Math.max(0d, actual - 100d));
            });


            Button cancelar =BloquesVista.botonSecundario("Cancelar cambios");
            cancelar.addClickListener(e -> {
                editando = false;
                actualizarDatos(m);
                Notification.show("Cambios descartados.", 2200, Notification.Position.TOP_CENTER);
            });


            Button guardar= BloquesVista.botonPrincipal("Guardar");
            guardar.addClickListener(e -> {
                try {
                    materialService.actualizarMaterial(m.getId(), gramos.getValue(), precio.getValue());
                    editando = false;

                    Material actualizadoAhora = materialService.listarOrdenados().stream()
                            .filter(mat -> mat.getId().equals(m.getId()))
                            .findFirst()
                            .orElse(m);

                    actualizarDatos(actualizadoAhora);
                    Notification.show("Material actualizado.", 2500, Notification.Position.TOP_CENTER);

                } catch (Exception ex) {
                    Notification.show("No pude guardar el material: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });


            HorizontalLayout botones =new HorizontalLayout(sumar100, restar100,cancelar,guardar);
            botones.setPadding(false);
            botones.setSpacing(true);
            botones.addClassName("material-acciones");


            contenido.add(id,titulo,subtitulo,datos,campos,botones);
            caja.add(foto,contenido);
        }



        private Div lineaDato(String etiqueta, Span valor) {
            Div linea =new Div();
            linea.addClassName("material-dato-linea");

            Span nombre =new Span(etiqueta);
            nombre.addClassName("material-dato-etiqueta");

            valor.addClassName("material-dato-valor");

            linea.add(nombre, valor);
            return linea;
        }



        private void marcarEditando() {
            editando = true;
            actualizado.setText("Editando, no se refresca esta tarjeta");
            actualizado.addClassName("material-dato-editando");
        }



        private void actualizarDatos(Material m) {
            stockActual.setText(textoStock(m));
            precioActual.setText(textoPrecio(m));
            actualizado.setText("Actualizado automáticamente");
            actualizado.removeClassName("material-dato-editando");

            gramos.setValue(m.getStockGramos() != null ? Double.valueOf(m.getStockGramos()) : 0d);
            precio.setValue(m.getPrecioPorCm3() != null ? m.getPrecioPorCm3().setScale(2, RoundingMode.HALF_UP) : null);
        }
    }
}