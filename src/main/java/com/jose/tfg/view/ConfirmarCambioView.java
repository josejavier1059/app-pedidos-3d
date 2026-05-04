package com.jose.tfg.view;
import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.UsuarioService;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.component.textfield.TextField;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.layout.MainLayout;



@Route(value="confirmar-cambio", layout= MainLayout.class)
@PageTitle("Confirmar cambio")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class ConfirmarCambioView extends VerticalLayout {




    public ConfirmarCambioView(VerificacionService verificacionService, UsuarioService usuarioService) {

        setSpacing(true);


        setPadding(true);


        var detalles= (SecurityUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();



        var usuario =detalles.getUsuario();

        var campoCodigo= new TextField("Código recibido");


        var tipo =verificacionService.getTipoEnCurso();

        var botonConfirmar = new Button();


        if (tipo == TipoVerificacion.CORREO) {
            botonConfirmar.setText("Confirmar nuevo correo");
            botonConfirmar.addClickListener(e -> {var codigo =campoCodigo.getValue().trim();
                if (!verificacionService.verificar(usuario,TipoVerificacion.CORREO, codigo))
                {


                    Notification.show("Código incorrecto o caducado", 3000, Notification.Position.MIDDLE);

                    return;
                }
                var nuevoCorreo =verificacionService.obtenerNuevoValor(usuario, TipoVerificacion.CORREO).orElse(null);


                if (nuevoCorreo !=null)
                {
                    usuario.setEmail(nuevoCorreo);

                    usuarioService.guardar(usuario);
                    verificacionService.eliminarCodigo(usuario, TipoVerificacion.CORREO);


                    getUI().ifPresent(ui -> ui.navigate("perfil"));
                }
            });
        }

        if (tipo== TipoVerificacion.CLAVE) {
            botonConfirmar.setText("Confirmar nueva contraseña");
            botonConfirmar.addClickListener(e -> {

                var codigo =campoCodigo.getValue().trim();
                if (!verificacionService.verificar(usuario,TipoVerificacion.CLAVE, codigo)) {


                    Notification.show("Código incorrecto o caducado", 3000, Notification.Position.MIDDLE);

                    return;
                }
                var nuevaClave = verificacionService.obtenerNuevoValor(usuario,TipoVerificacion.CLAVE).orElse(null);

                if (nuevaClave != null) {
                    usuario.setContraseña(usuarioService.getCodificador().encode(nuevaClave));
                    usuarioService.guardar(usuario);


                    verificacionService.eliminarCodigo(usuario, TipoVerificacion.CLAVE);

                    getUI().ifPresent(ui -> ui.navigate("perfil"));

                }
            });
        }


        var botonVolver = new Button("Volver al perfil", e -> getUI().ifPresent(ui -> ui.navigate("perfil")));

        add(new H2("Confirmar cambio"),campoCodigo, botonConfirmar, botonVolver);
    }
}
