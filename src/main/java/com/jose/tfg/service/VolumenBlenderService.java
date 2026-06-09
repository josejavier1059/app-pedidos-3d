package com.jose.tfg.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jose.tfg.model.Modelo3d;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;




@Service
public class VolumenBlenderService {

    @Value("${app.blender.path}")
    private String blenderPath;
    @Value("${app.storage.root}")
    private String storageRoot;



    private final StorageService storageService;
    private final StlMetricsService stlMetricsService;
    private final ObjectMapper objectMapper;

    public VolumenBlenderService(StorageService storageService,StlMetricsService stlMetricsService,
                                 ObjectMapper objectMapper) {

        this.storageService= storageService;

        this.stlMetricsService = stlMetricsService;
        this.objectMapper = objectMapper;
    }

    public BigDecimal calcularVolumen(Modelo3d modelo, String configJson) {

        if (modelo ==null) return null;


        if (modelo.getArchivoRuta() == null || modelo.getArchivoRuta().isBlank()) {
            return null;
        }


        try {

            Path stlEntrada=storageService.resolverRutaRelativa(modelo.getArchivoRuta());

            if (!Files.exists(stlEntrada)) {
                throw new RuntimeException("No existe el STL original: " + stlEntrada);
            }
            String json =configJson;
            if (json == null || json.isBlank()) {
                json = "{\"transform\":{\"scale\":1.0,\"rotX\":0,\"rotY\":0,\"rotZ\":0,\"pos\":[0,0,0]},\"cuts\":[]}";
            }

            String hash=hashCorto(
                    modelo.getId() + "_" +
                            modelo.getArchivoRuta() + "_" +
                            Files.size(stlEntrada) + "_" +
                            Files.getLastModifiedTime(stlEntrada).toMillis() + "_" +
                            json
            );

            Path script =Path.of(storageRoot, "blender", "apply_json_to_stl_for_volume.py");
           
            Path tmpDir = Path.of(storageRoot, "blender", "tmp_volumen");
            Path logFile = Path.of(storageRoot, "blender", "volumen_" + modelo.getId() + "_" + hash + ".log");

            validarEntradas(script,stlEntrada);


            Files.createDirectories(tmpDir);
            Files.createDirectories(logFile.getParent());

            Path jsonTemp = tmpDir.resolve("volumen_" + modelo.getId() + "_" + hash + ".json");
            Path stlTemporal =tmpDir.resolve("volumen_" + modelo.getId() + "_" + hash + ".stl");


            if (!Files.exists(stlTemporal)) {

                Object parsed=objectMapper.readValue(json,Object.class);

                Files.writeString(
                        jsonTemp,objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(parsed),
                        StandardCharsets.UTF_8,StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING
                );

                Path stlTemporalUnico= tmpDir.resolve(
                        "volumen_" + modelo.getId() + "_" + hash + "_" + UUID.randomUUID() + ".stl"
                );



                List<String> cmd =buildCommand(script, stlEntrada, stlTemporalUnico, jsonTemp);

                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.redirectErrorStream(true);

                pb.redirectOutput(logFile.toFile());

                Process p =pb.start();

                boolean terminado;

                try {
                    terminado = p.waitFor(90,TimeUnit.SECONDS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Se interrumpió Blender calculando el volumen", ie);
                }

                if (!terminado) {
                    p.destroyForcibly();
                    throw new RuntimeException("Blender tardó demasiado calculando el volumen.\nLog:\n" + leerLog(logFile));
                }


                int code=p.exitValue();

                if (code != 0) {
                    throw new RuntimeException("Blender falló calculando el volumen.\nLog:\n" + leerLog(logFile));
                }

                if (!Files.exists(stlTemporalUnico)) {
                    throw new RuntimeException("Blender terminó pero no generó STL temporal.\nLog:\n" + leerLog(logFile));
                }

                long tam =Files.size(stlTemporalUnico);



                if (tam <= 100) {
                    throw new RuntimeException("El STL temporal parece inválido (" + tam + " bytes).\nLog:\n" + leerLog(logFile));
                }

                Files.move(stlTemporalUnico, stlTemporal, StandardCopyOption.REPLACE_EXISTING);
            }

            StlMetricsService.Metrics metrics = stlMetricsService.calcular(stlTemporal);

            BigDecimal volumen =BigDecimal.valueOf(metrics.volumeCm3()).setScale(2, RoundingMode.HALF_UP);

            if (volumen.compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("El volumen calculado no es válido: " + volumen);
            }

            return volumen;


        } catch (Exception e) {
            throw new RuntimeException("No se pudo calcular el volumen real con Blender: " + e.getMessage(), e);
        }
    }

    private List<String> buildCommand(Path script,Path stlEntrada, Path stlSalida, Path jsonTemp) {

        List<String> cmd= new ArrayList<>();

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

    private void validarEntradas(Path script, Path stlEntrada) {

        if (!Files.exists(script)) {
            throw new IllegalStateException("No existe el script de Blender: " + script);
        }
        if (!Files.exists(stlEntrada)) {
            throw new IllegalStateException("No existe el STL original: " + stlEntrada);
        }
        Path blenderExe =Paths.get(blenderPath);
        if (!Files.exists(blenderExe)) {
            throw new IllegalStateException("Ruta de Blender inválida: " + blenderPath);
        }
    }



    private String leerLog(Path logFile) {

        try {
            if (!Files.exists(logFile)) return "";
            return Files.readString(logFile, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }




    private String hashCorto(String texto) {

        try {
            MessageDigest md= MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(texto.getBytes(StandardCharsets.UTF_8));

            StringBuilder sb = new StringBuilder();

            for (int i =0; i < 8 && i < digest.length; i++) {
                sb.append(String.format("%02x", digest[i]));
            }



            return sb.toString();

        } catch (Exception e) {
            return String.valueOf(Math.abs(texto.hashCode()));
        }
    }
}
