package com.jose.tfg.view.componentes;

import com.vaadin.flow.component.html.Span;



public class EstadosVista {


    public static Span pedido(String estado) {
        if (estado == null || estado.isBlank()) {

            return BloquesVista.estado("Sin estado","info");
        }

        String limpio = estado.trim();

        if ("PENDIENTE".equals(limpio)) {
            return BloquesVista.estado("Pendiente", "aviso");
        }

        if ("ASIGNADO".equals(limpio)) {
            return BloquesVista.estado("Asignado", "info");
        }

        if ("PREPARANDO_ARCHIVOS".equals(limpio)) {
            return BloquesVista.estado("Preparando archivos", "info");
        }

        if ("IMPRIMIENDO".equals(limpio)) {
            return BloquesVista.estado("Imprimiendo","info");
        }

        if ("FINALIZADO".equals(limpio)) {

            return BloquesVista.estado("Finalizado", "bien");
        }

        if ("ENVIADO".equals(limpio)) {
            return BloquesVista.estado("Enviado","bien");
        }

        if ("CANCELADO".equals(limpio)) {
            return BloquesVista.estado("Cancelado", "error");
        }

        if ("BLOQUEADO".equals(limpio)) {
            return BloquesVista.estado("Bloqueado","aviso");
        }

        return BloquesVista.estado(limpio, "info");
    }

    public static Span pago(String estado) {
        if (estado == null || estado.isBlank()) {
            return BloquesVista.estado("Pago sin confirmar", "aviso");
        }

        String limpio = estado.trim();

        if ("PAGADO".equals(limpio)) {
            return BloquesVista.estado("Pagado", "bien");

        }

        if ("PENDIENTE".equals(limpio)) {
            return BloquesVista.estado("Pago pendiente", "aviso");
        }

        if ("CANCELADO".equals(limpio)) {
            return BloquesVista.estado("Pago cancelado", "error");
        }

        if ("FALLIDO".equals(limpio)) {
            return BloquesVista.estado("Pago fallido", "error");
        }


        if ("REEMBOLSADO".equals(limpio)) {
            return BloquesVista.estado("Pago reembolsado", "info");
        }

        return BloquesVista.estado(limpio, "info");
    }

    public static Span item(String estado) {
        if (estado == null || estado.isBlank()) {
            return BloquesVista.estado("Pendiente","aviso");
        }

        String limpio = estado.trim();


        if ("PENDIENTE".equals(limpio)) {
            return BloquesVista.estado("Pendiente", "aviso");
        }

        if ("JSON_APLICADO".equals(limpio)) {
            return BloquesVista.estado("JSON aplicado", "info");
        }

        if ("GENERADO".equals(limpio)) {
            return BloquesVista.estado("STL generado", "bien");
        }

        if ("ERROR".equals(limpio)) {
            return BloquesVista.estado("Error","error");
        }

        return BloquesVista.estado(limpio, "info");
    }



    public static Span incidencia(String estado) {
        if (estado == null || estado.isBlank()) {
            return BloquesVista.estado("Sin estado","info");
        }

        String limpio = estado.trim();

        if ("ABIERTA".equals(limpio)) {
            return BloquesVista.estado("Abierta","aviso");
        }

        if ("EN_PROCESO".equals(limpio)) {
            return BloquesVista.estado("En proceso", "info");
        }

        if ("CERRADA".equals(limpio)) {
            return BloquesVista.estado("Cerrada", "bien");
        }

        return BloquesVista.estado(limpio, "info");

    }
}