package com.jose.tfg.controller;

import com.jose.tfg.model.EtiquetaEnvio;
import com.jose.tfg.repository.EtiquetaEnvioRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.format.DateTimeFormatter;

@Controller
public class LocalEtiquetaController {

    private final EtiquetaEnvioRepository etiquetaRepo;

    public LocalEtiquetaController(EtiquetaEnvioRepository etiquetaRepo) {
        this.etiquetaRepo =etiquetaRepo;
    }

    @GetMapping(value= "/demo/etiqueta/{pedidoId}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> verEtiquetaDemo(@PathVariable Long pedidoId) {

        EtiquetaEnvio e=etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);



        if (e == null) {
            return ResponseEntity.ok("""
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <title>Etiqueta no encontrada</title>
                    </head>
                    <body style="font-family: Arial; padding: 25px;">
                        <h2>No existe etiqueta para ese pedido</h2>
                        <p>No se ha encontrado ninguna etiqueta asociada al pedido indicado.</p>
                    </body>
                    </html>
                    """);
        }

        String fecha = "-";
        if (e.getCreadoEn() != null) {
            fecha = e.getCreadoEn().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        }

        String html = """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <title>Etiqueta de envío</title>

                    <style>
                        body {
                            font-family: Arial,sans-serif;
                            background-color: #eeeeee;margin: 0;
                            padding: 25px;
                        }.contenedor {
                            background-color: white;width: 850px;
                            margin: auto;border: 2px solid black;
                            padding: 25px;
                        }.cabecera {
                            border-bottom: 2px solid black;
                            padding-bottom: 12px;margin-bottom: 20px;
                        }.titulo {
                            font-size: 27px;font-weight: bold;
                            display: inline-block;
                        }.demo {
                            float: right;border: 2px solid darkred;
                            color: darkred;padding: 7px 10px;
                            font-weight: bold;font-size: 13px;
                            margin-top: 3px;
                        }.limpiar {
                            clear: both;
                        }.dato {
                            margin-bottom: 7px;font-size: 15px;
                        }.fila {
                            margin-top: 20px;
                        }.bloque {
                            border: 1px solid #333333;
                            padding: 12px;width: 390px;
                            min-height: 115px;display: inline-block;
                            vertical-align: top;
                        }.bloque-derecha {
                            margin-left: 18px;
                        }.subtitulo {
                            font-size: 12px;color: #555555;
                            text-transform: uppercase;margin-bottom: 10px;
                            font-weight: bold;
                        }.linea {
                            margin-bottom: 5px;
                        }.seguimiento {
                            border: 1px solid #333333;
                            margin-top: 18px;
                            padding: 12px;
                        }.codigo {
                            border: 2px dashed black;padding: 12px;
                            margin-top: 8px;
                            text-align: center; font-size: 25px;
                            font-weight: bold;letter-spacing: 1px;
                        }.aviso {
                            margin-top: 22px;
                            border-top: 1px solid #bbbbbb;
                            padding-top: 12px;color: #444444;
                            font-size: 13px;line-height: 1.4;
                        }
                    </style>
                </head>

                <body>
                    <div class="contenedor">

                        <div class="cabecera">
                            <div class="titulo">Etiqueta de envío local</div>
                            <div class="demo">DEMO / RESPALDO</div>
                            <div class="limpiar"></div>
                        </div>

                        <div class="dato">
                            <strong>Pedido:</strong> #%d
                        </div>

                        <div class="dato">
                            <strong>Fecha de generación:</strong> %s
                        </div>

                        <div class="fila">
                            <div class="bloque">
                                <div class="subtitulo">Datos del destinatario</div>

                                <div class="linea"><strong>%s</strong></div>
                                <div class="linea">%s</div>
                                <div class="linea">%s %s</div>
                                <div class="linea">%s</div>
                            </div>

                            <div class="bloque bloque-derecha">
                                <div class="subtitulo">Datos del paquete</div>

                                <div class="linea"><strong>Peso:</strong> %s kg</div>
                                <div class="linea"><strong>Largo:</strong> %s cm</div>
                                <div class="linea"><strong>Ancho:</strong> %s cm</div>
                                <div class="linea"><strong>Alto:</strong> %s cm</div>
                            </div>
                        </div>

                        <div class="seguimiento">
                            <div class="subtitulo">Código de seguimiento</div>
                            <div class="codigo">%s</div>
                        </div>

                        <div class="aviso">
                            Esta etiqueta se ha generado desde la propia aplicación como respaldo local.
                            Se usa cuando no se ha podido completar correctamente la operación con el
                            proveedor externo de transporte.El motivo es que no tengo cuernta con el proveedor.
                            Si la app sale a produccion algun dia, contratare el servicio y lo actualizare
                        </div>

                    </div>
                </body>
                </html>
                """.formatted(
                pedidoId,
                esc(fecha),
                esc(v(e.getNombreDestinatario())),
                esc(v(e.getDireccionEntrega())),
                esc(v(e.getCodigoPostal())),
                esc(v(e.getCiudad())),
                esc(v(e.getProvincia())),
                esc(num(e.getPesoKg())),
                esc(num(e.getLargoCm())),
                esc(num(e.getAnchoCm())),
                esc(num(e.getAltoCm())),
                esc(v(e.getCodigoSeguimiento()))
        );

        return ResponseEntity.ok(html);
    }


    private String v(String s) {
        if (s == null) {
            return "";
        }
        return s;
    }

    private String num(Double d) {
        if (d == null) {
            return "";
        }

        if (d.equals(Math.rint(d))) {
            return String.valueOf(d.longValue());
        }

        return String.valueOf(d);
    }

    private String esc(String s) {
        if (s == null) {
            return "";
        }

        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}