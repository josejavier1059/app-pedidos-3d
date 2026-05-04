package com.jose.tfg.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jose.tfg.model.EtiquetaEnvio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Service
public class ShippoService {



    public static class ResultadoEtiqueta {

        public String shipmentId;
        public String transactionId;
        public String labelUrl;
        public String trackingNumber;
        public boolean test;
        public LocalDateTime creadaEn;

    }


    @Value("${shippo.apiKey:}")
    private String apiKey;



    @Value("${shippo.origen.nombre:ESI UCA}")
    private String origenNombre;


    @Value("${shippo.origen.street1:Avda. Universidad de Cadiz, nº 10}")
    private String origenStreet1;

    @Value("${shippo.origen.city:Puerto Real}")
    private String origenCity;


    @Value("${shippo.origen.state:Cadiz}")
    private String origenState;

    @Value("${shippo.origen.zip:11519}")
    private String origenZip;


    @Value("${shippo.origen.country:ES}")
    private String origenCountry;

    private final ObjectMapper mapper= new ObjectMapper();



    public List<ShippoRateInfo> buscarTarifasDesde(EtiquetaEnvio e) {
        validarEtiqueta(e);



        try {
            String shipmentJson= construirShipmentJson(e);


            JsonNode shipmentResp=postJson("https://api.goshippo.com/shipments/",shipmentJson);


            
            System.out.println("SHIPMENT JSON ENVIADO A SHIPPO:");
            System.out.println(shipmentJson);
            


            
            System.out.println("RESPUESTA SHIPMENT DE SHIPPO:");
            System.out.println(shipmentResp.toPrettyString());
            



            JsonNode rates =shipmentResp.get("rates");
            if (rates == null || !rates.isArray() || rates.size() == 0) {
                throw new RuntimeException("No llegaron tarifas disponibles para ese envio.");
            }


            List<ShippoRateInfo> lista= new ArrayList<>();

            
            System.out.println("RATES DEVUELTAS POR SHIPPO:");

            for (int i= 0; i < rates.size(); i++) {
                JsonNode rate = rates.get(i);

                String rateId =txt(rate, "object_id");
                String provider= txt(rate,"provider");
                String amount= txt(rate, "amount");
                String currency = txt(rate,"currency");


                String service ="sin servicio";
                if (rate.has("servicelevel") && rate.get("servicelevel").has("name")) {
                    service= rate.get("servicelevel").get("name").asText();
                }


                String estimatedDays = "";

                if (rate.has("estimated_days") && !rate.get("estimated_days").isNull()) {
                    estimatedDays = rate.get("estimated_days").asText();
                }



                System.out.println("RATE #" + i);
                System.out.println("  object_id: " + rateId);
                System.out.println("  provider : " + provider);
                System.out.println("  amount   : " + amount);
                System.out.println("  currency : " + currency);
                System.out.println("  service  : " + service);
                System.out.println("  days     : " + estimatedDays);
                System.out.println("----------------------------------------");

                lista.add(new ShippoRateInfo(rateId,provider, service,amount, currency, estimatedDays));
            }
            



            return lista;


        } catch (Exception ex) {

            throw new RuntimeException("Shippo fallo buscando tarifas: " + ex.getMessage(), ex);

        }
    }



    public ResultadoEtiqueta generarEtiquetaDesdeConRate(EtiquetaEnvio e,String rateId) {
        validarEtiqueta(e);

        if (rateId == null || rateId.isBlank()) {
            throw new RuntimeException("No se ha elegido ninguna tarifa");
        }


        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException("Falta shippo.apiKey");
        }

        try {
            String txJson = """
            {
              "rate": "%s",
              "label_file_type": "PDF",
              "async": false
            }
            """.formatted(esc(rateId));

            
            System.out.println("JSON ENVIADO PARA TRANSACTION:");
            System.out.println(txJson);
            

            JsonNode txResp= postJson("https://api.goshippo.com/transactions/", txJson);

        
            System.out.println("RESPUESTA TRANSACTION DE SHIPPO:");
            System.out.println(txResp.toPrettyString());
            

            boolean ok=txResp.has("status") && "SUCCESS".equalsIgnoreCase(txResp.get("status").asText());
            if (!ok) {

                String msg =txResp.has("messages") ? txResp.get("messages").toString() : "sin detalles";
                throw new RuntimeException("Shippo transaction no SUCCESS: " + msg);

            }



            ResultadoEtiqueta r= new ResultadoEtiqueta();
            r.shipmentId = txResp.has("shipment") ? txResp.get("shipment").asText() : null;
            r.transactionId =txResp.has("object_id") ? txResp.get("object_id").asText() : null;
            r.labelUrl = txResp.has("label_url") ? txResp.get("label_url").asText() : null;
            r.trackingNumber=txResp.has("tracking_number") ? txResp.get("tracking_number").asText() : null;
            r.test = txResp.has("test") && txResp.get("test").asBoolean();
            r.creadaEn = LocalDateTime.now();


            return r;

        } catch (Exception ex) {

            throw new RuntimeException("Shippo fallo generando la etiqueta: " + ex.getMessage(), ex);

        }
    }




    private void validarEtiqueta(EtiquetaEnvio e) {
        if (apiKey == null || apiKey.isBlank()) throw new RuntimeException("Falta shippo.apiKey");
        if (e == null) throw new RuntimeException("Faltan los datos de envio");
        if (e.getNombreDestinatario() == null || e.getNombreDestinatario().isBlank()) throw new RuntimeException("Falta nombre destinatario");
        if (e.getDireccionEntrega() == null || e.getDireccionEntrega().isBlank()) throw new RuntimeException("Falta direccion de entrega");
        if (e.getCiudad() == null || e.getCiudad().isBlank()) throw new RuntimeException("Falta ciudad");
        if (e.getProvincia() == null || e.getProvincia().isBlank()) throw new RuntimeException("Falta provincia");
        if (e.getCodigoPostal() == null || e.getCodigoPostal().isBlank()) throw new RuntimeException("Falta codigo postal");
        if (e.getPesoKg() == null || e.getPesoKg() <= 0) throw new RuntimeException("Falta peso (kg)");
        if (e.getLargoCm() == null || e.getLargoCm() <= 0) throw new RuntimeException("Falta largo (cm)");
        if (e.getAnchoCm() == null || e.getAnchoCm() <= 0) throw new RuntimeException("Falta ancho (cm)");
        if (e.getAltoCm() == null || e.getAltoCm() <= 0) throw new RuntimeException("Falta alto (cm)");
    }


    private String construirShipmentJson(EtiquetaEnvio e) {
        String countryDestino= "ES";


        return """
        {
          "address_from": {
            "name": "%s",
            "street1": "%s",
            "city": "%s",
            "state": "%s",
            "zip": "%s",
            "country": "%s"
          },
          "address_to": {
            "name": "%s",
            "street1": "%s",
            "city": "%s",
            "state": "%s",
            "zip": "%s",
            "country": "%s"
          },
          "parcels": [{
            "length": "%s",
            "width": "%s",
            "height": "%s",
            "distance_unit": "cm",
            "weight": "%s",
            "mass_unit": "kg"
          }],
          "async": false
        }
        """.formatted(
                esc(origenNombre), esc(origenStreet1),esc(origenCity), esc(origenState),esc(origenZip), esc(origenCountry),
                esc(e.getNombreDestinatario()), esc(e.getDireccionEntrega()), esc(e.getCiudad()),
                esc(e.getProvincia()), esc(e.getCodigoPostal()), esc(countryDestino),
                esc(num(e.getLargoCm())),esc(num(e.getAnchoCm())), esc(num(e.getAltoCm())),
                esc(num(e.getPesoKg()))
        );
    }




    private JsonNode postJson(String url,String json) throws Exception {
        java.net.HttpURLConnection con =(java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        con.setRequestProperty("Authorization", "ShippoToken " + apiKey);
        con.setRequestProperty("Content-Type", "application/json");

        byte[] bytes =json.getBytes(StandardCharsets.UTF_8);
        con.setRequestProperty("Content-Length", String.valueOf(bytes.length));

        try (java.io.OutputStream os=con.getOutputStream()) {
            os.write(bytes);
        }



        int code= con.getResponseCode();
        java.io.InputStream is = (code >= 200 && code < 300) ? con.getInputStream() : con.getErrorStream();

        String body;
        try (is) {
            body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        if (code < 200 || code >= 300) {
            System.out.println("ERROR HTTP SHIPPO");
            System.out.println("URL  -> " + url);
            System.out.println("CODE -> " + code);
            System.out.println("BODY -> " + body);
            throw new RuntimeException("HTTP " + code + " -> " + body);
        }

        System.out.println("HTTP OK SHIPPO -> " + url);
        System.out.println(body);

        return mapper.readTree(body);
    }

    private String txt(JsonNode node,String field) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asText() : "";
    }





    private String esc(String s) {
        
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");

    }





    private String num(Double d) {
        if (d== null) return "";
        if (d.equals(Math.rint(d))) {
            return String.valueOf(d.longValue());
        }
        return String.valueOf(d);
    }
}