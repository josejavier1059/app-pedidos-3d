package com.jose.tfg.view;
import com.jose.tfg.model.TipoVerificacion;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.jose.tfg.service.UsuarioService;
import com.jose.tfg.service.DireccionService;
import com.vaadin.flow.component.textfield.EmailField;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;


@Route(value= "editar-perfil", layout = MainLayout.class)
@PageTitle("Editar Perfil")
@RolesAllowed({"CLIENTE", "EMPLEADO","ADMINISTRADOR"})
public class EditarPerfilView extends VerticalLayout {



    public EditarPerfilView(VerificacionService verificacionService, UsuarioService usuarioService,DireccionService direccionService){

        addClassName("isla-pagina");
        setSpacing(false);


        setPadding(false);
        setWidthFull();

        var detalles =(SecurityUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        var usuario=detalles.getUsuario();

        var campoNombre=new TextField("Nombre");
        var campoCalle=new TextField("Calle");

        var campoNumero=new TextField("Número");

        var campoPiso=new TextField("Piso / puerta");

        var campoCp=new TextField("Código postal");
        var campoCiudad =new TextField("Ciudad");


        var campoEmail =new EmailField("Nuevo correo");

        var campoClaveActual=new PasswordField("Contraseña actual");


        var campoNuevaClave =new PasswordField("Nueva contraseña");



        var campoRepetirClave =new PasswordField("Repetir nueva contraseña");


        campoNombre.setValue(usuario.getNombre() != null ? usuario.getNombre() : "");


        DireccionService.DatosDireccion direccionActual =direccionService.separarDireccionPerfil(usuario.getDireccion());

        campoCalle.setValue(direccionActual.getCalle());
        campoNumero.setValue(direccionActual.getNumero());

        campoPiso.setValue(direccionActual.getPiso());

        campoCp.setValue(direccionActual.getCodigoPostal());
        campoCiudad.setValue(direccionActual.getCiudad());


        campoEmail.setValue(usuario.getEmail());

        campoNombre.setMaxLength(80);
        campoCalle.setMaxLength(80);
        campoNumero.setMaxLength(15);
        campoPiso.setMaxLength(20);
        campoCp.setMaxLength(5);
        campoCiudad.setMaxLength(50);

        campoNombre.setWidthFull();
        campoCalle.setWidthFull();
        campoNumero.setWidthFull();
        campoPiso.setWidthFull();
        campoCp.setWidthFull();
        campoCiudad.setWidthFull();
        campoEmail.setWidthFull();
        campoClaveActual.setWidthFull();
        campoNuevaClave.setWidthFull();
        campoRepetirClave.setWidthFull();


        var botonNombre = BloquesVista.botonPrincipal("Guardar nombre");
        botonNombre.addClickListener(e -> {
            try {
                usuarioService.actualizarNombre(usuario, campoNombre.getValue());
                Notification.show("Nombre actualizado",2500, Notification.Position.MIDDLE);
                getUI().ifPresent(ui -> ui.navigate("perfil"));
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.MIDDLE);
            }
        });



        var botonDireccion = BloquesVista.botonPrincipal("Guardar dirección");
        botonDireccion.addClickListener(e -> {
            try {
                String direccionFinal=direccionService.construirDireccionPerfil(
                                campoCalle.getValue(),campoNumero.getValue(),campoPiso.getValue(),campoCp.getValue(),
                                campoCiudad.getValue());


                usuarioService.actualizarDireccion(usuario,direccionFinal);
                Notification.show("Dirección actualizada", 2500, Notification.Position.MIDDLE);
                getUI().ifPresent(ui -> ui.navigate("perfil"));
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage(), 3500,Notification.Position.MIDDLE);
            }
        });

        var botonCorreo = BloquesVista.botonPrincipal("Cambiar correo");
        botonCorreo.addClickListener(e -> {
            var nuevoCorreo=campoEmail.getValue().trim();

            if (nuevoCorreo.equals(usuario.getEmail())) {
                Notification.show("El correo no ha cambiado", 3000, Notification.Position.MIDDLE);
                return;
            }

            verificacionService.generar(usuario, TipoVerificacion.CORREO, nuevoCorreo, nuevoCorreo);
            getUI().ifPresent(ui -> ui.navigate("confirmar-cambio"));
        });



        var botonClave= BloquesVista.botonPrincipal("Cambiar contraseña");
        botonClave.addClickListener(e -> {

            var actual =campoClaveActual.getValue().trim();


            var nueva= campoNuevaClave.getValue().trim();

            var repetir=campoRepetirClave.getValue().trim();

            if (actual.isBlank() || nueva.isBlank() || repetir.isBlank()){

                Notification.show("Completa todos los campos", 3000, Notification.Position.MIDDLE);

                return;

            }

            if (nueva.length() < 6) {

                Notification.show("La nueva contraseña debe tener al menos 6 caracteres",3000, Notification.Position.MIDDLE);
                return;

            }

            if (!usuarioService.getCodificador().matches(actual, usuario.getContraseña())) {
                Notification.show("La contraseña actual no es correcta",3000, Notification.Position.MIDDLE);
                return;}




            if (!nueva.equals(repetir)) {

                Notification.show("La nueva contraseña no coincide",3000,Notification.Position.MIDDLE);

                return;

            }

            verificacionService.generar(usuario,TipoVerificacion.CLAVE,nueva, usuario.getEmail());
            getUI().ifPresent(ui -> ui.navigate("confirmar-cambio"));
        });

        var botonCancelar=BloquesVista.botonSecundario("Volver al perfil");
        botonCancelar.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("perfil")));

        add(
                BloquesVista.titulo("Editar perfil"),
                BloquesVista.subtitulo("Actualiza los datos de tu cuenta. Los cambios sensibles requieren verificación por correo.")
        );

        Div layout =new Div();
        layout.addClassName("editar-perfil-layout");

        Div datosBasicos =crearPanel("Datos personales", "Estos cambios se guardan directamente en tu perfil.");
        datosBasicos.add(campoNombre,botonNombre);


        Div camposDireccion= new Div();

        camposDireccion.addClassName("auth-form-grid");



        camposDireccion.add(
                campoCalle,campoNumero,
                campoPiso,campoCp,campoCiudad);


        datosBasicos.add(camposDireccion,botonDireccion);


        Div seguridad =crearPanel("Seguridad y acceso", "Para cambiar el correo o la contraseña se enviará un código de verificación.");
        seguridad.add(campoEmail,botonCorreo,campoClaveActual,campoNuevaClave,campoRepetirClave,botonClave);

        Div ayuda =new Div();
        ayuda.addClassName("perfil-panel");

        Div tituloAyuda =new Div();
        tituloAyuda.addClassName("perfil-panel-titulo");
        tituloAyuda.setText("Consejos");

        ayuda.add(tituloAyuda);
        
        ayuda.add(consejo("Si cambias el correo, el código se enviará al correo nuevo."));
        ayuda.add(consejo("La contraseña nueva debe tener al menos 6 caracteres."));
        ayuda.add(botonCancelar);

        layout.add(datosBasicos,seguridad,ayuda);

        add(layout);
    }

    private Div crearPanel(String titulo,String texto) {

        Div panel =new Div();
        panel.addClassName("perfil-panel");

        Div tituloPanel =new Div();
        tituloPanel.addClassName("perfil-panel-titulo");
        tituloPanel.setText(titulo);

        Span descripcion =new Span(texto);
        descripcion.addClassName("editar-perfil-texto");

        panel.add(tituloPanel,descripcion);

        return panel;
    }

    private Div consejo(String texto) {

        Div fila =new Div();
        fila.addClassName("editar-perfil-consejo");
        fila.setText(texto);

        return fila;
    }
}
