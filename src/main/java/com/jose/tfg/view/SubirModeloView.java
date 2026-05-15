package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.ModeloService;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.FileBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.InputStream;
import java.nio.file.Files;

@Route(value="subir-modelo",layout= MainLayout.class)
@PageTitle("Subir modelo")
@RolesAllowed({"ADMINISTRADOR","EMPLEADO","CLIENTE"})
public class SubirModeloView extends VerticalLayout {

    private final ModeloService modeloService;

    private FileBuffer buffer;
    private String nombreOriginal;

    private Span textoArchivo = new Span("Todavía no has seleccionado ningún archivo STL.");

    public SubirModeloView(ModeloService modeloService) {

        this.modeloService = modeloService;

        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);


        setWidthFull();

        add(BloquesVista.titulo("Subir modelo"),BloquesVista.subtitulo("Carga un archivo STL para guardarlo en Isla3dLab y poder usarlo en pedidos."));

        TextField campoNombre=new TextField("Nombre del modelo");
        campoNombre.setWidthFull();
        campoNombre.setPlaceholder("Ejemplo: soporte mando, miniatura, caja personalizada...");

        RadioButtonGroup<VisibilidadModelo> visibilidad =new RadioButtonGroup<>();
        visibilidad.setLabel("Visibilidad");
        visibilidad.setItems(VisibilidadModelo.PUBLICO, VisibilidadModelo.PRIVADO);
        visibilidad.setValue(VisibilidadModelo.PRIVADO);

        buffer= new FileBuffer();

        Upload upload= new Upload(buffer);
        upload.setAcceptedFileTypes(".stl");
        upload.setMaxFileSize(300 * 1024 *1024);
        upload.setDropAllowed(true);
        upload.addClassName("subida-upload");

        Button botonGuardar = BloquesVista.botonPrincipal("Guardar modelo");
        botonGuardar.setEnabled(false);

        Button volverMisModelos = BloquesVista.botonSecundario("Volver a mis modelos");
        volverMisModelos.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("mis-modelos")));

        Button volverCatalogo = BloquesVista.botonSecundario("Volver al catálogo");
        volverCatalogo.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("catalogo")));

        textoArchivo.addClassName("subida-archivo");

        upload.addSucceededListener(e -> {
            nombreOriginal =e.getFileName();
            botonGuardar.setEnabled(true);
            textoArchivo.setText("Archivo cargado: " + nombreOriginal);

            Notification.show("Archivo cargado y listo: " + nombreOriginal,
                    2500, Notification.Position.BOTTOM_START);
        });

        upload.addFailedListener(e -> {
            botonGuardar.setEnabled(false);

            nombreOriginal =null;
            textoArchivo.setText("No se ha podido cargar el archivo.");

            String motivo= "";

            if (e.getReason() !=null && e.getReason().getMessage() != null) {
                motivo = e.getReason().getMessage();
            }


            Notification.show("No se pudo subir el archivo. " + motivo,
                    4000, Notification.Position.MIDDLE);
        });

        botonGuardar.addClickListener(e -> {

            try {
                String nombre=campoNombre.getValue();

                if (nombre == null || nombre.trim().isEmpty()) {
                    Notification.show("Ponle un nombre al modelo antes de guardarlo.",2500, Notification.Position.MIDDLE);
                    return;
                }

                if (buffer == null || buffer.getFileData() == null) {
                    Notification.show("Sube un archivo STL antes de guardar.",2500, Notification.Position.MIDDLE);
                    return;
                }

                if (nombreOriginal== null || nombreOriginal.isBlank()) {
                    Notification.show("No se ha detectado correctamente el nombre del archivo.",2500, Notification.Position.MIDDLE);
                    return;
                }

                Usuario actual = usuarioActual();

                botonGuardar.setEnabled(false);

                try (InputStream in = Files.newInputStream(buffer.getFileData().getFile().toPath())) {

                    ModeloService.ResultadoSubida resultado = modeloService.subirModelo(
                            actual,
                            nombre.trim(),
                            visibilidad.getValue(),
                            in,
                            nombreOriginal
                    );

                    if (!resultado.isMetricasCalculadas()) {
                        Notification.show("Modelo guardado, pero no se pudieron calcular bien las medidas del STL.",
                                3500, Notification.Position.BOTTOM_START);
                    }

                    if (!resultado.isPreviewGenerada()) {
                        Notification.show("Modelo guardado, pero no se pudo crear la vista previa.",
                                3500, Notification.Position.BOTTOM_START);
                    }
                }

                resetFormulario(campoNombre,visibilidad, upload,botonGuardar);

                Notification.show("Modelo guardado correctamente.",2500,Notification.Position.BOTTOM_START);

            } catch (Exception ex) {
                botonGuardar.setEnabled(true);
                Notification.show("Error guardando el modelo: " + ex.getMessage(),4500, Notification.Position.MIDDLE);
            }
        });

        Div panelFormulario = crearPanelFormulario(
                campoNombre,
                visibilidad,upload,textoArchivo,botonGuardar,volverMisModelos,
                volverCatalogo
        );

        Div panelAyuda = crearPanelAyuda();

        Div layout = new Div();
        layout.addClassName("subida-layout");
        layout.add(panelFormulario, panelAyuda);

        add(layout);
    }

    private Div crearPanelFormulario(TextField campoNombre,
                                     RadioButtonGroup<VisibilidadModelo> visibilidad,
                                     Upload upload,Span textoArchivo,Button botonGuardar,Button volverMisModelos,
                                     Button volverCatalogo) {

        Div panel= new Div();
        panel.addClassName("subida-panel");
        Div titulo = new Div();
        titulo.setText("Datos del modelo");
        titulo.addClassName("subida-panel-titulo");
        Div texto =new Div();
        texto.setText("Indica un nombre sencillo para reconocer el modelo y después sube el archivo STL.");
        texto.addClassName("subida-panel-texto");

        Div acciones = new Div();

        acciones.addClassName("subida-acciones");
        acciones.add(botonGuardar, volverMisModelos, volverCatalogo);

        panel.add(titulo, texto, campoNombre,visibilidad, upload, textoArchivo, acciones);

        return panel;

    }

    private Div crearPanelAyuda() {
        Div panel =new Div();
        panel.addClassName("subida-panel");
        Div titulo = new Div();
        titulo.setText("Antes de guardar");
        titulo.addClassName("subida-panel-titulo");

        Div pasos = new Div();
        pasos.addClassName("subida-info");


        pasos.add(
                paso("1", "El archivo debe estar en formato STL."),
                paso("2", "El sistema intentará calcular medidas y volumen automáticamente."),
                paso("3", "También se intentará generar una vista previa del modelo."),
                paso("4", "Si marcas el modelo como público, podrá aparecer en el catálogo.")
        );

        Div aviso = new Div();
        aviso.addClassName("subida-aviso");
        aviso.setText("Si la vista previa o las medidas fallan, el modelo puede guardarse igualmente. Podrás revisarlo después.");

        panel.add(titulo,pasos, aviso);

        return panel;

    }

    private Div paso(String numero,String texto) {
        Div fila = new Div();
        fila.addClassName("subida-paso");
        Span n =new Span(numero);
        n.addClassName("subida-numero");

        Span t = new Span(texto);

        fila.add(n, t);


        return fila;
    }

    private void resetFormulario(TextField campoNombre, RadioButtonGroup<VisibilidadModelo> visibilidad,
                                 Upload upload, Button botonGuardar) {

        campoNombre.clear();
        visibilidad.setValue(VisibilidadModelo.PRIVADO);

        buffer=new FileBuffer();
        upload.setReceiver(buffer);
        botonGuardar.setEnabled(false);
        nombreOriginal =null;
        textoArchivo.setText("Todavía no has seleccionado ningún archivo STL.");
    }

    private Usuario usuarioActual() {

        Object auth =SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (auth instanceof SecurityUserDetails) {
            SecurityUserDetails detalles =(SecurityUserDetails) auth;
            return detalles.getUsuario();
        }

        throw new RuntimeException("No hay un usuario autenticado");
    }
}