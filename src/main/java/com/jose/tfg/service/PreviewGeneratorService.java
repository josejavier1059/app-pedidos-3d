package com.jose.tfg.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;



@Service
public class PreviewGeneratorService {

    private static final Logger log =LoggerFactory.getLogger(PreviewGeneratorService.class);

    @Value("${app.blender.path}")
    private String blenderPath;

    @Value("${app.storage.root}")
    private String storageRoot;

    public void generarPreview(Path stlAbsoluto, Path pngAbsoluto) {

        Path script =getScriptPath();
        Path logFile= getLogPath();

        // validar antes de lanzar Blender
        validarEntradas(stlAbsoluto, pngAbsoluto,script);

        try {
            Files.createDirectories(logFile.getParent());
            Files.createDirectories(pngAbsoluto.toAbsolutePath().normalize().getParent());

            List<String> cmd =buildCommand(script, stlAbsoluto,pngAbsoluto);

            ProcessBuilder pb=new ProcessBuilder(cmd);

            // stdout+stderr --> fichero por si bendee falla mirar log
            pb.redirectErrorStream(true);
            pb.redirectOutput(logFile.toFile());

            log.info("Comienzo a generar la preview con Blender -> {}",pngAbsoluto.getFileName());

            Process p=pb.start();

            int code;

            try {
                code = p.waitFor();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Se interrumpió la generación de la preview.",ie);
            }


            if (code !=0) {
                String txt = safeReadLog(logFile);
                throw new RuntimeException("Blender falló (code=" + code + "). Log: " +logFile + "\n" + txt);
            }


        } catch (IOException e) {
            throw new RuntimeException("No se pudo generar preview (I/O): " + e.getMessage(), e);
        }
    }


    private Path getScriptPath() {
        return Path.of(storageRoot, "blender","render_preview.py");
    }



    private Path getLogPath() {
        return Path.of(storageRoot, "blender","last_preview.log");
    }


    private List<String> buildCommand(Path script,Path stl, Path png) {
        List<String> cmd =new ArrayList<>();
        cmd.add(blenderPath);
        cmd.add("-b");
        cmd.add("-P");
        cmd.add(script.toString());
        cmd.add("--");
        cmd.add(stl.toString());
        cmd.add(png.toString());
        return cmd;
    }



    private void validarEntradas(Path stlAbsoluto, Path pngAbsoluto, Path script) {

        if (stlAbsoluto == null || pngAbsoluto == null) {
            throw new IllegalArgumentException("Las rutas STL/PNG no pueden ser null");
        }


        if (!Files.exists(stlAbsoluto)) {
            throw new IllegalArgumentException("No existe el STL: "+ stlAbsoluto);
        }


        if (!Files.exists(script)) {
            throw new IllegalStateException("No existe el script de Blender: " +script);
        }

        Path blenderExe = Paths.get(blenderPath);
        if (!Files.exists(blenderExe)) {
            throw new IllegalStateException("Ruta de Blender inválida: " +blenderPath);
        }
    }



    private String safeReadLog(Path logFile) {
        try {

            if (!Files.exists(logFile)) return "";
            return Files.readString(logFile, StandardCharsets.UTF_8);

        } catch (Exception ignored) {
            return "";
        }
    }
}
