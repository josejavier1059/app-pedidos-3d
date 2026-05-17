package com.jose.tfg.view;
import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.UsuarioService;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.component.textfield.TextField;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

@Route(value="confirmar-cambio", layout= MainLayout.class)
@PageTitle("Confirmar cambio")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class ConfirmarCambioView extends VerticalLayout {




    public ConfirmarCambioView(VerificacionService verificacionService, UsuarioService usuarioService) {

        addClassName("isla-pagina");
        setSpacing(false);


        setPadding(false);


        var detalles= (SecurityUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();



        var usuario =detalles.getUsuario();

        var campoCodigo= new TextField("Código recibido");
        campoCodigo.setWidthFull();


        var tipo =verificacionService.getTipoEnCurso();

        add(
                BloquesVista.titulo("Confirmar cambio"),
                BloquesVista.subtitulo(textoSubtitulo(tipo))
        );

        Div layout = new Div();
        layout.addClassName("perfil-layout");

        Div panel =new Div();
        panel.addClassName("perfil-panel");

        Div tituloPanel =new Div();
        tituloPanel.addClassName("perfil-panel-titulo");
        tituloPanel.setText("Código de verificación");


        Span texto = new Span(textoAyuda(tipo));
        texto.addClassName("editar-perfil-texto");

        var botonConfirmar = new Button();
        botonConfirmar.getElement().getThemeList().add("primary");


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


        var botonVolver = BloquesVista.botonSecundario("Volver al perfil");
        botonVolver.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("perfil")));

        Div acciones =new Div();
        acciones.addClassName("editar-perfil-acciones");
        acciones.add(botonConfirmar,botonVolver);

        panel.add(tituloPanel,texto,campoCodigo,acciones);

        Div ayuda =BloquesVista.tarjeta("Seguridad de la cuenta", "Este paso evita que se cambie el correo o la contraseña sin confirmar antes la identidad del usuario.");

        layout.add(panel,ayuda);
        add(layout);
    }

    private String textoSubtitulo(TipoVerificacion tipo) {

        if (tipo == TipoVerificacion.CORREO) {
            return "Confirma el código enviado al nuevo correo para completar el cambio.";
        }

        if (tipo == TipoVerificacion.CLAVE) {
            return "Confirma el código enviado a tu correo para guardar la nueva contraseña.";
        }

        return "Introduce el código recibido para finalizar el cambio pendiente.";
    }

    private String textoAyuda(TipoVerificacion tipo) {

        if (tipo == TipoVerificacion.CORREO) {
            return "El correo no cambiará hasta que el código sea correcto.";
        }

        if (tipo == TipoVerificacion.CLAVE) {
            return "La nueva contraseña solo se guardará después de validar este código.";
        }

        return "No hay un cambio claro en curso. Si el código falla, vuelve al perfil y empieza de nuevo.";
    }
}
