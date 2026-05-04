package com.jose.tfg.service;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.stereotype.Service;


import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.UUID;

@Service
public class StorageService {


    @Value("${app.storage.root}")
    private String storageRoot;



    @Value("${app.storage.modelsDir:models}")
    private String modelsDir;



    @Value("${app.storage.previewsDir:previews}")
    private String previewsDir;

    @Value("${app.storage.generatedDir:generated}")
    private String generatedDir;

    public ResultadoGuardado guardarStl(InputStream input,String nombreOriginal) {
    

        // lo primero es filtrar, cualquier cosa que no sea un stl fuera
        if (nombreOriginal ==null) {nombreOriginal="modelo.stl";}

        String nombre = nombreOriginal.trim();
        if (!nombre.toLowerCase().endsWith(".stl")) {
            throw new IllegalArgumentException("Solo se permite .stl");
        }

        try {


            Path base =Paths.get(storageRoot);

            Path carpetaModelos= base.resolve(modelsDir);

            Files.createDirectories(carpetaModelos);



            String uuid = UUID.randomUUID().toString();


            String nombreFinal = uuid + ".stl";

            Path destino = carpetaModelos.resolve(nombreFinal);

            // cuidado con los duplicados
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            long total = 0;



            //importante no sobreescribir los modelos de otra persona
            try (OutputStream out= Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW)) {
                
                
                byte[] buffer = new byte[8192];
                
                int leidos;

                
                while ((leidos=input.read(buffer)) != -1) {
                    out.write(buffer,0,leidos);

                    sha.update(buffer,0,leidos);


                    total +=leidos;
                }
            }


            ResultadoGuardado res= new ResultadoGuardado();

            res.rutaRelativa=modelsDir + "/"+ nombreFinal;

            res.bytes=total;
            res.sha256= toHex(sha.digest());

            return res;


        } catch (Exception e) {
            throw new RuntimeException("No se pudo gurdar el STL: " + e.getMessage(), e);
        }
    }

    public Path resolverRutaRelativa(String rutaRelativa) {

        if (rutaRelativa == null || rutaRelativa.isBlank()) {

            throw new IllegalArgumentException("La ruta  esta vacia");
            
        }

        if (rutaRelativa.contains("..")) {
            throw new IllegalArgumentException("Ruta sospechosa: " + rutaRelativa);
        }

        Path root =Paths.get(storageRoot).toAbsolutePath().normalize();
        Path destino= root.resolve(rutaRelativa).normalize();


        if (!destino.startsWith(root)) {
            throw new RuntimeException("La ruta esta fuera de storageRoot");
        }


        return destino;
    }




    public Path getGeneratedDirAbs() {
        Path root =Paths.get(storageRoot).toAbsolutePath().normalize();
        return root.resolve(generatedDir).normalize();
    }

    public String getGeneratedDirRel() {
        return generatedDir;
    }

    private String toHex(byte[] bytes) {



        StringBuilder sb=new StringBuilder();

        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }

        return sb.toString();
    }

    public static class ResultadoGuardado {

        private String rutaRelativa;

        private long bytes;
        private String sha256;


        public String getRutaRelativa() { return rutaRelativa; }

        public long getBytes() { return bytes; }
        
        public String getSha256() { return sha256; }
    }
}