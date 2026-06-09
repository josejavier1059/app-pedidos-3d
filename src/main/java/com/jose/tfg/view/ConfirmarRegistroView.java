package com.jose.tfg.view;


import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.TipoVerificacion;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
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

        addClassName("auth-pagina");
        setSpacing(false);

        setPadding(false);
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setSizeFull();

        Div tarjeta =new Div();
        tarjeta.addClassName("auth-card");

        H1 titulo =new H1("Confirma tu cuenta");
        titulo.addClassName("auth-titulo");

        Span subtitulo =new Span("Introduce el código que hemos enviado al correo indicado durante el registro.");
        subtitulo.addClassName("auth-subtitulo");

        Div aviso =new Div();
        aviso.addClassName("auth-aviso");
        aviso.setText("No recargues esta página hasta finalizar el registro, porque los datos todavía están guardados de forma temporal.");


        Div mensaje =new Div();
        mensaje.addClassName("auth-mensaje-error");
        mensaje.setVisible(false);


        var campoCodigo =new TextField("Código que te hemos enviado");
        campoCodigo.setWidthFull();

        var botonFinalizar=new Button("Finalizar registro");
        botonFinalizar.getElement().getThemeList().add("primary");

        var botonVolver = new Button("Volver a registro", e -> UI.getCurrent().navigate("registro"));
        botonVolver.getElement().getThemeList().add("secondary");

        Div acciones =new Div();
        acciones.addClassName("auth-acciones");
        acciones.add(botonFinalizar,botonVolver);

        botonFinalizar.addClickListener(evt -> {

            var sesion= VaadinSession.getCurrent();

            String email =(String) sesion.getAttribute("email");


            String nombre=(String) sesion.getAttribute("nombre");

            String clave =(String) sesion.getAttribute("clave");

            String direccion= (String) sesion.getAttribute("direccion");

            if (email == null || nombre== null || clave == null || direccion== null)
            {
                mensaje.setText("Se han perdido los datos. Vuelve a la pantalla de registro para intentarlo otra vez.");
                mensaje.setVisible(true);

                return;
            }

            String codigo =campoCodigo.getValue().trim();


            if (!verificacionService.verificarTemporal(email,TipoVerificacion.CORREO, codigo))
            {
                mensaje.setText("El código no es válido o ha caducado.");
                mensaje.setVisible(true);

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




            UI.getCurrent().navigate("inicio");
        });


        tarjeta.add(titulo,subtitulo,aviso,mensaje,campoCodigo,acciones);
        add(tarjeta);
    }
}
