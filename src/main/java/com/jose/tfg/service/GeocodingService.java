package com.jose.tfg.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jose.tfg.model.GeocodeCache;
import com.jose.tfg.repository.GeocodeCacheRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Service
public class GeocodingService {

    public static class LatLon {
        public final double lat;
        public final double lon;
        public LatLon(double lat,double lon){ this.lat=lat; this.lon=lon; }
    }



    private final GeocodeCacheRepository cacheRepo;
    private final ObjectMapper mapper= new ObjectMapper();



    @Value("${geocoder.nominatimBase:https://nominatim.openstreetmap.org}")
    private String baseUrl;

    @Value("${geocoder.userAgent:TFG-Impresion3D/1.0}")
    private String userAgent;


    @Value("${geocoder.minDelayMs:1100}")
    private long minDelayMs;

    private long ultimoMs =0;



    public GeocodingService(GeocodeCacheRepository cacheRepo) {
        this.cacheRepo= cacheRepo;
    }


    public LatLon geocodePrimero(String query) {

        String q =normalizar(query);


        GeocodeCache hit= cacheRepo.findByQueryNormalizada(q).orElse(null);
        if (hit != null && hit.getLat() != null && hit.getLon() != null) {
            return new LatLon(hit.getLat(), hit.getLon());
        }


        dormirSiHaceFalta();


        try {
            String url = baseUrl + "/search?format=json&q=" + URLEncoder.encode(q, StandardCharsets.UTF_8)
                    + "&limit=1&addressdetails=0";

            java.net.HttpURLConnection con= (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            con.setRequestMethod("GET");
            con.setRequestProperty("User-Agent", userAgent);


            int code =con.getResponseCode();
            if (code < 200 || code >= 300) throw new RuntimeException("HTTP " + code);



            String body;
            try (java.io.InputStream is=con.getInputStream()) {
                body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            JsonNode arr = mapper.readTree(body);
            if (!arr.isArray() || arr.size() == 0) {
                guardarCacheVacio(q);
                throw new RuntimeException("No encontré coordenadas para: " + q);
            }



            JsonNode obj = arr.get(0);
            double lat = Double.parseDouble(obj.get("lat").asText());
            double lon= Double.parseDouble(obj.get("lon").asText());



            GeocodeCache nuevo = new GeocodeCache();
            nuevo.setQueryNormalizada(q);
            nuevo.setLat(lat);
            nuevo.setLon(lon);
            nuevo.setActualizadoEn(LocalDateTime.now());
            cacheRepo.save(nuevo);


            return new LatLon(lat,lon);

        } catch (Exception ex) {
            throw new RuntimeException("Fallo geocoding: " + ex.getMessage(), ex);
        }
    }




    private void guardarCacheVacio(String q) {
        GeocodeCache nuevo=new GeocodeCache();
        nuevo.setQueryNormalizada(q);
        nuevo.setLat(null);
        nuevo.setLon(null);
        nuevo.setActualizadoEn(LocalDateTime.now());
        cacheRepo.save(nuevo);
    }



    private String normalizar(String q) {
        if (q == null) return "";
        return q.trim().replaceAll("\\s+"," ");
    }




    private synchronized void dormirSiHaceFalta() {
        long ahora= System.currentTimeMillis();
        long delta=ahora - ultimoMs;
        if (delta < minDelayMs) {
            try { Thread.sleep(minDelayMs - delta); } catch (InterruptedException ignored) {}
        }
        ultimoMs = System.currentTimeMillis();
    }
}