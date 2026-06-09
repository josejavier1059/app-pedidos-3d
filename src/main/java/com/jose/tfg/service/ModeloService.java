package com.jose.tfg.service;

import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jose.tfg.model.Rol;
import java.time.LocalDateTime;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ModeloService {

    private final Modelo3dRepository repoModelos;
    private final StorageService storage;
    private final PreviewGeneratorService previewGen;
    private final StlMetricsService stlMetrics;
    private final VolumenBlenderService volumenBlenderService;

    public ModeloService(Modelo3dRepository repoModelos,StorageService storage,
                         PreviewGeneratorService previewGen,StlMetricsService stlMetrics,
                         VolumenBlenderService volumenBlenderService) {
        this.repoModelos =repoModelos;
        this.storage= storage;
        this.previewGen = previewGen;
        this.stlMetrics = stlMetrics;
        this.volumenBlenderService =volumenBlenderService;
    }





    @Transactional
    public ResultadoSubida subirModelo(Usuario actual,String nombre,VisibilidadModelo visibilidad,InputStream in,String nombreOriginal) {


        if (actual == null) {

            throw new RuntimeException("No hay usuario autenticado");
        }


        if (nombre == null || nombre.trim().isBlank()) {
            throw new RuntimeException("Ponle un nombre al modelo");
        }


        if (in == null) {

            throw new RuntimeException("No se recibio el archivo STL");

        }



        StorageService.ResultadoGuardado guardado= storage.guardarStl(in, nombreOriginal);

        Path stlAbs = storage.resolverRutaRelativa(guardado.getRutaRelativa());

        Float volCm3 = null;
        Float sx = null;
        Float sy = null;
        Float sz = null;
        boolean metricasCalculadas = false;



        try {
            StlMetricsService.Metrics met = stlMetrics.calcular(stlAbs);

            sx = (float) met.sizeXmm();
            sy = (float) met.sizeYmm();
            sz = (float) met.sizeZmm();
            volCm3 = (float) met.volumeCm3();



            metricasCalculadas= true;

        } catch (Exception ignored) {

            metricasCalculadas= false;

        }

        try {
            Modelo3d tmpModelo =new Modelo3d();
            tmpModelo.setArchivoRuta(guardado.getRutaRelativa());

            BigDecimal volBlender =volumenBlenderService.calcularVolumen(tmpModelo,null);

            if (volBlender != null) {
                volCm3 =volBlender.floatValue();
                metricasCalculadas= true;
            }

        } catch (Exception ignored) {

        }



        Modelo3d modelo= new Modelo3d();
        modelo.setNombre(nombre.trim());
        modelo.setArchivoRuta(guardado.getRutaRelativa());
        modelo.setNombreArchivoOriginal(nombreOriginal);
        modelo.setTamanoBytes(guardado.getBytes());
        modelo.setSha256(guardado.getSha256());
        modelo.setPropietario(actual);
        modelo.setVisibilidad(visibilidad != null ? visibilidad : VisibilidadModelo.PRIVADO);
        modelo.setVolumenCm3(volCm3);
        modelo.setAlturaMax(sz);
        modelo.setAnchoMax(sx);
        modelo.setLargoMax(sy);


        boolean previewGenerada= intentarGenerarPreview(modelo, guardado.getRutaRelativa());


        Modelo3d guardadoModelo=repoModelos.save(modelo);


        ResultadoSubida res = new ResultadoSubida();
        res.setModelo(guardadoModelo);
        res.setMetricasCalculadas(metricasCalculadas);
        res.setPreviewGenerada(previewGenerada);

        return res;
    }

    private boolean intentarGenerarPreview(Modelo3d modelo,String stlRel) {


        try {
            String uuid= sacarUuidDesdeRuta(stlRel);
            String previewRel = "previews/" + uuid + ".png";

            Path stlAbs= storage.resolverRutaRelativa(stlRel);
            Path pngAbs=storage.resolverRutaRelativa(previewRel);

            Files.createDirectories(pngAbs.getParent());


            previewGen.generarPreview(stlAbs, pngAbs);

            modelo.setPreviewRuta(previewRel);
            return true;



        } catch (Exception ex) {
            modelo.setPreviewRuta(null);
            return false;
        }
    }

    private String sacarUuidDesdeRuta(String stlRel) {


        String nombreArchivo = stlRel.substring(stlRel.lastIndexOf("/") + 1);

        return nombreArchivo.replace(".stl", "");
    }



    @Transactional
    public void eliminarModelo(Long modeloId, Usuario actual) {


        if (actual == null) {
            throw new RuntimeException("No hay usuario autenticado");
        }
        Modelo3d modelo = repoModelos.findByIdConPropietario(modeloId)
                .orElseThrow(() -> new RuntimeException("No se encontró el modelo"));



        boolean esDuenio =modelo.getPropietario() != null
                && modelo.getPropietario().getId() != null
                && modelo.getPropietario().getId().equals(actual.getId());

        boolean esEmpleadoOAdmin= actual.getRol() == Rol.EMPLEADO
                || actual.getRol() == Rol.ADMINISTRADOR;



        if (!esDuenio && !esEmpleadoOAdmin) {
            throw new RuntimeException("No tienes permiso para eliminar este modelo");
        }



        if (modelo.isEliminado()) {
            return;
        }



        modelo.setEliminado(true);
        modelo.setFechaEliminado(LocalDateTime.now());

        repoModelos.save(modelo);
    }


    public static class ResultadoSubida {

        private Modelo3d modelo;
        private boolean metricasCalculadas;
        private boolean previewGenerada;

        public Modelo3d getModelo() {

            return modelo;
        }

        public void setModelo(Modelo3d modelo) {
            this.modelo = modelo;
        }

        public boolean isMetricasCalculadas() {
            return metricasCalculadas;

        }

        public void setMetricasCalculadas(boolean metricasCalculadas) {
            this.metricasCalculadas = metricasCalculadas;
        }



        public boolean isPreviewGenerada() {
            return previewGenerada;
        }


        public void setPreviewGenerada(boolean previewGenerada) {
            this.previewGenerada = previewGenerada;

        }
    }
}