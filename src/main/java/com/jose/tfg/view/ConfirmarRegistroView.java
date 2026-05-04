package com.jose.tfg.view;


import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.jose.tfg.service.UsuarioService;
import com.jose.tfg.service.VerificacionService;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.auth.AnonymousAllowed;





@Route("confirmar-registro")
@PageTitle("Confirmar Registro")
@AnonymousAllowed
public class ConfirmarRegistroView extends VerticalLayout {



    public ConfirmarRegistroView(VerificacionService verificacionService,UsuarioService usuarioService) {

        setSpacing(true);

        setPadding(true);
        setAlignItems(Alignment.CENTER);


        add(new H1("Confirma tu cuenta"));


        Notification.show("No recargues esta página o PERDERAS el registro",1000000,Notification.Position.MIDDLE);

        var campoCodigo =new TextField("Código que te hemos enviado");

        var botonFinalizar=new Button("Finalizar Registro");

        var botonVolver = new Button("Volver a registro", e -> UI.getCurrent().navigate("registro"));
        botonFinalizar.addClickListener(evt -> {

            var sesion= VaadinSession.getCurrent();

            String email =(String) sesion.getAttribute("email");


            String nombre=(String) sesion.getAttribute("nombre");

            String clave =(String) sesion.getAttribute("clave");

            String direccion= (String) sesion.getAttribute("direccion");

            if (email == null || nombre== null || clave == null || direccion== null)
            {
                Notification.show("Se han perdido los datos. Por favor, vuelve a registrarte.");

                UI.getCurrent().navigate("registro");
                return;
            }

            String codigo =campoCodigo.getValue().trim();


            if (!verificacionService.verificarTemporal(email,TipoVerificacion.CORREO, codigo))
            {
                Notification.show("El código no es válido o ha caducado");

                return;
            }

            Usuario nuevo =new Usuario();
            nuevo.setNombre(nombre);


            nuevo.setEmail(email);

            nuevo.setContraseña(usuarioService.getCodificador().encode(clave));
            nuevo.setDireccion(direccion);

            nuevo.setRol(com.jose.tfg.model.Rol.CLIENTE);

            usuarioService.guardar(nuevo);

            verificacionService.eliminarCodigoTemporal(email,TipoVerificacion.CORREO);



            UI.getCurrent().getPage().executeJs(
                    "const form =document.createElement('form');" + "form.method ='POST';" + "form.action = '/login';" + "form.style.display = 'none';" +

                            "const inputEmail =document.createElement('input');" + "inputEmail.name ='username';"+ "inputEmail.value = $0;" + "form.appendChild(inputEmail);" +

                            "const inputClave= document.createElement('input');" +"inputClave.name = 'password';" + "inputClave.value = $1;" + "form.appendChild(inputClave);" +

                            "document.body.appendChild(form);" +"form.submit();",email, clave
            );


            sesion.setAttribute("nombre",null);

            sesion.setAttribute("email", null);
            sesion.setAttribute("clave",null);

            sesion.setAttribute("direccion", null);


            Notification.show("¡Registro completado con éxito!");

            UI.getCurrent().navigate("inicio");
        });


        add(campoCodigo,botonFinalizar,botonVolver);
    }
}
