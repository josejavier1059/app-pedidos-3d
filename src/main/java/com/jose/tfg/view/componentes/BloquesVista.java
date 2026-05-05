package com.jose.tfg.view.componentes;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;

public class BloquesVista {

    public static H2 titulo(String texto) {

        H2 titulo =new H2(texto);
        titulo.addClassName("titulo-vista");
        return titulo;
    }

    public static Span subtitulo(String texto) {
        Span subtitulo= new Span(texto);
        subtitulo.addClassName("subtitulo-vista");
        return subtitulo;
    }



    public static Div tarjeta(String titulo, String texto) {

        Div caja= new Div();
        caja.addClassName("isla-card");

        Div tituloCaja =new Div();
        tituloCaja.setText(titulo);

        tituloCaja.addClassName("isla-card-titulo");

        Div textoCaja = new Div();
        textoCaja.setText(texto);
        textoCaja.addClassName("isla-card-texto");

        caja.add(tituloCaja,textoCaja);

        return caja;
    }



    public static Div tarjetaConContenido(String titulo,String texto, Component... contenido) {
        Div caja =tarjeta(titulo, texto);

        if (contenido !=null) {
            for (Component c : contenido) {
                caja.add(c);
            }
        }


        return caja;

    }


    public static Div tarjetaEstadistica(String titulo,String numero,String texto) {

        Div caja=new Div();
        caja.addClassName("isla-card");

        Div tituloCaja = new Div();
        tituloCaja.setText(titulo);
        tituloCaja.addClassName("isla-card-titulo");


        Span numeroCaja= new Span(numero);
        numeroCaja.addClassName("numero-resumen");

        Div textoCaja = new Div();
        textoCaja.setText(texto);
        textoCaja.addClassName("isla-card-texto");

        caja.add(tituloCaja, numeroCaja,textoCaja);


        return caja;
    }




    public static Span estado(String texto,String tipo) {

        Span chip =new Span(texto);
        chip.addClassName("estado-pildora");

        if ("bien".equals(tipo)) {
            chip.addClassName("estado-bien");
        } else if ("aviso".equals(tipo)) {
            chip.addClassName("estado-aviso");
        } else if ("error".equals(tipo)) {
            chip.addClassName("estado-error");
        } else {
            chip.addClassName("estado-info");
        }

        return chip;
    }



    public static Div grid2(Component... elementos) {
        Div grid=new Div();
        grid.addClassNames("isla-grid", "isla-grid-2");

        if (elementos !=null) {

            grid.add(elementos);

        }

        return grid;

    }



    public static Div grid3(Component... elementos) {

        Div grid =new Div();
        grid.addClassNames("isla-grid", "isla-grid-3");

        if (elementos !=null) {
            grid.add(elementos);
        }

        return grid;
    }


    public static Button botonPrincipal(String texto) {
        Button boton= new Button(texto);
        boton.getElement().getThemeList().add("primary");
        return boton;
    }



    public static Button botonSecundario(String texto) {
        Button boton = new Button(texto);
        boton.getElement().getThemeList().add("secondary");
        return boton;
    }

    
}