package com.jose.tfg.view;
import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.html.Paragraph;
import com.jose.tfg.service.UsuarioService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.EmailField;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.layout.MainLayout;




@Route(value= "editar-perfil", layout = MainLayout.class)
@PageTitle("Editar Perfil")
@RolesAllowed({"CLIENTE", "EMPLEADO","ADMINISTRADOR"})
public class EditarPerfilView extends VerticalLayout {



    public EditarPerfilView(VerificacionService verificacionService, UsuarioService usuarioService) {

        setSpacing(true);


        setPadding(true);

        var detalles =(SecurityUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        var usuario=detalles.getUsuario();

        var campoNombre=new TextField("Nombre");

        var campoDireccion= new TextField("Dirección");


        var campoEmail =new EmailField("Nuevo correo");

        var campoClaveActual=new PasswordField("Contraseña actual");


        var campoNuevaClave =new PasswordField("Nueva contraseña");



        var campoRepetirClave =new PasswordField("Repetir nueva contraseña");


        campoNombre.setValue(usuario.getNombre() != null ? usuario.getNombre() : "");
        
        campoDireccion.setValue(usuario.getDireccion() != null ? usuario.getDireccion() : "");
        
        
        campoEmail.setValue(usuario.getEmail());

        campoNombre.setMaxLength(80);
        campoDireccion.setMaxLength(180);


        var botonNombre = new Button("Guardar nombre", e -> {
            try {
                usuarioService.actualizarNombre(usuario, campoNombre.getValue());
                Notification.show("Nombre actualizado",2500, Notification.Position.MIDDLE);
                getUI().ifPresent(ui -> ui.navigate("perfil"));
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.MIDDLE);
            }
        });



        var botonDireccion = new Button("Guardar dirección", e -> {
            try {
                usuarioService.actualizarDireccion(usuario, campoDireccion.getValue());
                Notification.show("Dirección actualizada", 2500, Notification.Position.MIDDLE);
                getUI().ifPresent(ui -> ui.navigate("perfil"));
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage(), 3500,Notification.Position.MIDDLE);
            }
        });

        var botonCorreo = new Button("Cambiar correo", e -> {
            var nuevoCorreo=campoEmail.getValue().trim();

            if (nuevoCorreo.equals(usuario.getEmail())) {
                Notification.show("El correo no ha cambiado", 3000, Notification.Position.MIDDLE);
                return;
            }

            verificacionService.generar(usuario, TipoVerificacion.CORREO, nuevoCorreo, nuevoCorreo);
            getUI().ifPresent(ui -> ui.navigate("confirmar-cambio"));
        });



        var botonClave= new Button("Cambiar contraseña", e -> {

            var actual =campoClaveActual.getValue().trim();


            var nueva= campoNuevaClave.getValue().trim();

            var repetir=campoRepetirClave.getValue().trim();

            if (actual.isBlank() || nueva.isBlank() || repetir.isBlank()) 
            {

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

        var botonCancelar=new Button("Volver al perfil", e -> getUI().ifPresent(ui -> ui.navigate("perfil")));

        add(
                new H2("Editar perfil"), new Paragraph("Modificar nombre"),
                campoNombre, botonNombre, new Paragraph("Modificar dirección"),
                campoDireccion,botonDireccion,
                new Paragraph("Modificar correo"),campoEmail,
                botonCorreo,new Paragraph("Modificar contraseña"),campoClaveActual,
                campoNuevaClave,campoRepetirClave, botonClave, botonCancelar
        );
    }
}