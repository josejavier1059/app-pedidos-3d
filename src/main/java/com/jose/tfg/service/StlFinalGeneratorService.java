package com.jose.tfg.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.PedidoItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;





import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;




@Service
public class StlFinalGeneratorService {

    private static final Logger log=LoggerFactory.getLogger(StlFinalGeneratorService.class);




    @Value("${app.blender.path}")
    private String blenderPath;




    @Value("${app.storage.root}")
    private String storageRoot;

    @Value("${app.storage.generatedDir:generated}")
    private String generatedDir;


    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    public StlFinalGeneratorService(StorageService storageService, ObjectMapper objectMapper) {

        this.storageService= storageService;
        this.objectMapper=objectMapper;

    }





    public String generarStlFinal(PedidoItem item) {

        if (item == null) {
            throw new IllegalArgumentException("El item no puede ser null");
        }


        if (item.getModelo() == null) {
            throw new IllegalArgumentException("El item no tiene modelo");
        }

        Modelo3d modelo = item.getModelo();

        if (modelo.getArchivoRuta() == null || modelo.getArchivoRuta().isBlank()) {
            throw new IllegalArgumentException("El modelo no tiene archivo STL original");
        }



        Path stlEntrada = storageService.resolverRutaRelativa(modelo.getArchivoRuta());
        if (!Files.exists(stlEntrada)) {
            throw new IllegalArgumentException("No existe el STL original: " + stlEntrada);
        }


        String json = item.getConfiguracionJson();
        if (json == null || json.isBlank()) {
            json = "{\"transform\":{\"scale\":1.0,\"rotX\":0,\"rotY\":0,\"rotZ\":0,\"pos\":[0,0,0]},\"cuts\":[]}";
        }



        Path script =Path.of(storageRoot, "blender", "apply_json_to_stl.py");

        Path logFile= Path.of(storageRoot, "blender", "last_apply_json.log");
        Path tempDir= Path.of(storageRoot, "blender", "tmp");

        Path outDir = Path.of(storageRoot, generatedDir);


        validarEntradas(script,stlEntrada);

        try {
            Files.createDirectories(tempDir);
            Files.createDirectories(outDir);
            Files.createDirectories(logFile.getParent());
            String base= "pedido_item_" + item.getId() + "_" + UUID.randomUUID();
            Path jsonTemp = tempDir.resolve(base + ".json");
            Path stlSalida = outDir.resolve(base + ".stl");

            Object parsed =objectMapper.readValue(json, Object.class);


            Files.writeString(
                    jsonTemp,
                    objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(parsed),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );



            List<String> cmd= buildCommand(script, stlEntrada,stlSalida, jsonTemp);



            ProcessBuilder pb= new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);

            pb.redirectOutput(logFile.toFile());

            log.info("Generando STL final para item {}", item.getId());

            Process p =pb.start();


            int code;
            try {
                code = p.waitFor();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Se interrumpio la generacion del STL final", ie);
            }



            if (code != 0) {
                String txt = safeReadLog(logFile);
                throw new RuntimeException(
                        "Blender fallo (code=" + code + ").\nLog:\n" + txt
                );
            }



            if (!Files.exists(stlSalida)) {
                String txt = safeReadLog(logFile);
                throw new RuntimeException(
                        "Blender termino pero no genero el STL de salida.\nLog:\n" + txt
                );
            }



            long tam=Files.size(stlSalida);
            if (tam <=100) {
                String txt = safeReadLog(logFile);
                throw new RuntimeException(
                        "El STL generado pesa demasiado poco y parece invalido (" + tam + " bytes).\nLog:\n" + txt
                );
            }


            return generatedDir + "/" + stlSalida.getFileName().toString();

        } catch (IOException e) {

            throw new RuntimeException("No se pudo generar el STL final: " + e.getMessage(), e);

        }
    }

    private List<String> buildCommand(Path script,Path stlEntrada, Path stlSalida,Path jsonTemp) {
        List<String> cmd =new ArrayList<>();
        cmd.add(blenderPath);
        cmd.add("-b");
        cmd.add("-P");
        cmd.add(script.toString());
        cmd.add("--");
        cmd.add(stlEntrada.toString());
        cmd.add(stlSalida.toString());
        cmd.add(jsonTemp.toString());
        return cmd;
    }




    private void validarEntradas(Path script,Path stlEntrada) {
        if (!Files.exists(script)) {
            throw new IllegalStateException("No existe el script de Blender: " + script);
        }


        if (!Files.exists(stlEntrada)) {
            throw new IllegalStateException("No existe el STL de entrada: " + stlEntrada);
        }


        Path blenderExe =Paths.get(blenderPath);
        if (!Files.exists(blenderExe)) {
            throw new IllegalStateException("Ruta de Blender invalida: " + blenderPath);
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