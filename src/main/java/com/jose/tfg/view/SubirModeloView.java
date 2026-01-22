package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.PreviewGeneratorService;
import com.jose.tfg.service.StorageService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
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
import com.jose.tfg.service.StlMetricsService;


import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Route(value="subir-modelo",layout= MainLayout.class)
@PageTitle("Subir modelo")
// quizas no sea relevante para empleado y admin
@RolesAllowed({"ADMINISTRADOR","EMPLEADO","CLIENTE"})
public class SubirModeloView extends VerticalLayout {

    private Modelo3dRepository repoModelos;
    private StorageService storage;
    private PreviewGeneratorService previewGen;
    private StlMetricsService stlMetrics;

    private FileBuffer buffer;
    private String nombreOriginal;

    public SubirModeloView(Modelo3dRepository repoModelos, StorageService storage,PreviewGeneratorService previewGen, StlMetricsService stlMetrics) {


        this.repoModelos= repoModelos;
        this.storage = storage;
        this.previewGen=previewGen;
        this.stlMetrics=stlMetrics;

        setPadding(true);
        setSpacing(true);

        add(new H2("Subir STL"));

        TextField campoNombre=new TextField("Nombre del modelo");
        campoNombre.setWidthFull();
        campoNombre.setPlaceholder("Ejemplo: Soporte mando, Miniatura, Caja..........");

        RadioButtonGroup<VisibilidadModelo> visibilidad =new RadioButtonGroup<>();
        visibilidad.setLabel("Visibilidad");

        visibilidad.setItems(VisibilidadModelo.PUBLICO, VisibilidadModelo.PRIVADO);

        visibilidad.setValue(VisibilidadModelo.PRIVADO);

        buffer= new FileBuffer();

        Upload upload= new Upload(buffer);
        //quizas en un futuro acepte más tipos
        upload.setAcceptedFileTypes(".stl");
        //aprox 300 mb, si lo comercializo deberia de subir el limite a premium
        upload.setMaxFileSize(300 * 1024 *1024);

        upload.setDropAllowed(true);

        Button botonGuardar = new Button("Guardar");

        botonGuardar.setEnabled(false);

        upload.addSucceededListener(e -> {
            nombreOriginal =e.getFileName();
            botonGuardar.setEnabled(true);
            Notification.show("Archivo cargado y listo: " + nombreOriginal,2000, Notification.Position.BOTTOM_START);
        });


        upload.addFailedListener(e -> {
            botonGuardar.setEnabled(false);
            Notification.show("No se pudo subir el archivo,intentalo otra vez: " + e.getReason().getMessage(),
                    4000,Notification.Position.MIDDLE);
        });

        botonGuardar.addClickListener(e -> {

            try {
                String nombre=campoNombre.getValue();

                if (nombre == null || nombre.trim().isEmpty()) {
                    Notification.show("Ponle un nombre al modelo",2500, Notification.Position.MIDDLE);
                    return;
                }

                if (buffer == null || buffer.getFileData() ==null) {
                    Notification.show("Sube un STL antes de guardar",2500,Notification.Position.MIDDLE);
                    return;
                }

                Usuario actual = usuarioActual();



                try (InputStream in = Files.newInputStream(buffer.getFileData().getFile().toPath())) {

                    StorageService.ResultadoGuardado guardado = storage.guardarStl(in, nombreOriginal);


                    Path stlAbs= storage.resolverRutaRelativa(guardado.getRutaRelativa());

                    Float volCm3 =null;

                    Float sx= null;
                    Float sy=null;
                    Float sz =null;

                    try {

                        StlMetricsService.Metrics met= stlMetrics.calcular(stlAbs);

                        sx=(float) met.sizeXmm();

                        sy=(float) met.sizeYmm();
                        sz=(float) met.sizeZmm();


                        volCm3= (float) met.volumeCm3();

                    } catch (Exception exMet) {


                        Notification.show("Ojo: no pude calcular medidas/volumen del STL",
                                2500, Notification.Position.BOTTOM_START);
                    }









                    Modelo3d modelo = new Modelo3d();
                    modelo.setNombre(nombre.trim());
                    modelo.setArchivoRuta(guardado.getRutaRelativa());
                    modelo.setNombreArchivoOriginal(nombreOriginal);
                    modelo.setTamanoBytes(guardado.getBytes());
                    modelo.setSha256(guardado.getSha256());
                    modelo.setPropietario(actual);
                    modelo.setVisibilidad(visibilidad.getValue());
                    modelo.setVolumenCm3(volCm3);
                    modelo.setAlturaMax(sz);
                    modelo.setAnchoMax(sx);
                    modelo.setLargoMax(sy);
                    // si la preview falla, no quiero perder el modelo subido
                    intentarGenerarPreview(modelo,guardado.getRutaRelativa());

                    repoModelos.save(modelo);
                }

                resetFormulario(campoNombre,visibilidad, upload,botonGuardar);

                Notification.show("MODELO GUARDADO CORRECTAMENTE",2500,Notification.Position.BOTTOM_START);

            } catch (Exception ex) {
                Notification.show("Error guardando: "+ ex.getMessage(),4500, Notification.Position.MIDDLE);
            }
        });

        add(campoNombre,visibilidad, upload,botonGuardar);
    }

    private void intentarGenerarPreview(Modelo3d modelo,String stlRel) {


        try {

            String uuid =sacarUuidDesdeRuta(stlRel);
            String previewRel= "previews/" + uuid + ".png";



            Path stlAbs=storage.resolverRutaRelativa(stlRel);
            Path pngAbs =storage.resolverRutaRelativa(previewRel);

            Files.createDirectories(pngAbs.getParent());


            previewGen.generarPreview(stlAbs,pngAbs);


            modelo.setPreviewRuta(previewRel);


        } catch (Exception ex) {
            modelo.setPreviewRuta(null);
            Notification.show("Modelo guardado, pero no se pudo crear la preview por algún motivo",
                    3000,Notification.Position.BOTTOM_START);
        }
    }

    private String sacarUuidDesdeRuta(String stlRel) {

        String nombreArchivo= stlRel.substring(stlRel.lastIndexOf("/") + 1);

        return nombreArchivo.replace(".stl","");
    }



    private void resetFormulario(TextField campoNombre, RadioButtonGroup<VisibilidadModelo> visibilidad,
                                 Upload upload, Button botonGuardar){


        campoNombre.clear();
        visibilidad.setValue(VisibilidadModelo.PRIVADO);

        buffer=new FileBuffer();
        upload.setReceiver(buffer);


        botonGuardar.setEnabled(false);
        nombreOriginal =null;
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
