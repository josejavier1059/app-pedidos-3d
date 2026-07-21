package com.jose.tfg.service;
import com.jose.tfg.model.EtiquetaEnvio;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.TrackingCheckpoint;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.EtiquetaEnvioRepository;
import com.jose.tfg.repository.TrackingCheckpointRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class EnvioDemoService {

    private final EtiquetaEnvioRepository etiquetaRepo;
    private final TrackingCheckpointRepository checkpointRepo;
    private final PedidoService pedidoService;
    private final ShippoService shippoService;
    private final GeocodingService geocodingService;
    private final DireccionService direccionService;
    public EnvioDemoService(EtiquetaEnvioRepository etiquetaRepo,
                            TrackingCheckpointRepository checkpointRepo,PedidoService pedidoService,
                            ShippoService shippoService,GeocodingService geocodingService,DireccionService direccionService) {
        this.etiquetaRepo = etiquetaRepo;
        this.checkpointRepo =checkpointRepo;
        this.pedidoService = pedidoService;
        this.shippoService= shippoService;
        this.geocodingService= geocodingService;
        this.direccionService =direccionService;
    }




    @Transactional(readOnly =true)
    public EtiquetaEnvio etiquetaDePedidoSiPermite(Usuario yo,Long pedidoId) {

        Pedido p = pedidoService.verPedidoSiPermite(yo, pedidoId);
        if (p == null) return null;


        if (yo.getRol() == Rol.EMPLEADO) {
            if (p.getEmpleadoAsignado() == null) return null;
            if (!p.getEmpleadoAsignado().getId().equals(yo.getId())) return null;
        }


        return etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);
    }

    @Transactional(readOnly =true)
    public boolean tieneSeguimientoSiPermite(Usuario yo, Long pedidoId) {
        EtiquetaEnvio etiqueta= etiquetaDePedidoSiPermite(yo,pedidoId);
        if (etiqueta == null) {
            return false;
        }

        boolean tieneTracking=etiqueta.getCodigoSeguimiento() != null
                        && !etiqueta.getCodigoSeguimiento().isBlank();

        boolean tienePdf=etiqueta.getUrlPdf() != null&& !etiqueta
                        .getUrlPdf().isBlank();



        return tieneTracking || tienePdf;
    }



    @Transactional(readOnly =true)
    public boolean etiquetaGeneradaSiPermite(Usuario yo, Long pedidoId){
        EtiquetaEnvio etiqueta=etiquetaDePedidoSiPermite(yo,pedidoId);
        return etiquetaYaGenerada(etiqueta);
    }



    @Transactional(readOnly =true)
    public EtiquetaEnvio datosInicialesDePedidoSiPermite(Usuario yo,
            Long pedidoId){
        Pedido pedido=pedidoService.verPedidoSiPermite(yo,pedidoId);
        if (pedido ==null) {
            return null;

        }


        if (yo.getRol()== Rol.EMPLEADO) {

            if (pedido.getEmpleadoAsignado()== null) {
                return null;

            }
            if (!pedido.getEmpleadoAsignado().getId().equals(yo.getId())) {
                return null;}


        }

        EtiquetaEnvio existente= etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);



        if (existente !=null) {return existente;}



        EtiquetaEnvio datos = new EtiquetaEnvio();


        datos.setPedido(pedido);


        if (pedido.getCliente()== null) {return datos;}

        datos.setNombreDestinatario(
                pedido.getCliente().getNombre());


        DireccionService.DatosDireccion direccion=direccionService.separarDireccionPerfil(pedido.getCliente().getDireccion());

        datos.setDireccionEntrega(
                direccionService.construirLineaEntrega(direccion.getCalle(),
                        direccion.getNumero(),direccion.getPiso())
        );

        datos.setCodigoPostal(direccion.getCodigoPostal());



        datos.setCiudad(direccion.getCiudad());

        return datos;
    }


    @Transactional
    public EtiquetaEnvio guardarBorradorEtiqueta(Usuario yo, Long pedidoId,EtiquetaEnvio datos) {

        Pedido p =pedidoService.verPedidoSiPermite(yo, pedidoId);
        if (p == null) throw new RuntimeException("No tienes permiso");

        exigirEmpleadoAsignadoOAdmin(
                yo,
                p
        );

        validarDatosEnvio(datos);

        EtiquetaEnvio etiqueta=etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);


        if (etiqueta ==null) {

            etiqueta=new EtiquetaEnvio();


            etiqueta.setPedido(p);
            etiqueta.setModoTest(true);


            etiqueta.setCreadoEn(LocalDateTime.now());

        } else if (etiquetaYaGenerada(etiqueta)) {

            throw new RuntimeException("La etiqueta ya está generada y sus datos de envío no pueden modificarse");
        }

        copiarDatosBasicos(etiqueta,datos);

        return etiquetaRepo.save(etiqueta);

    }



    @Transactional(readOnly = true)
    public List<ShippoRateInfo> buscarTarifas(Usuario yo, Long pedidoId,EtiquetaEnvio datos) {

        Pedido p= pedidoService.verPedidoSiPermite(yo,pedidoId);
        if (p == null) throw new RuntimeException("No tienes permiso");


        exigirEmpleadoAsignadoOAdmin(yo,p);
        validarDatosEnvio(datos);

        EtiquetaEnvio existente =etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);

        if (etiquetaYaGenerada(existente)) {
            throw new RuntimeException(
                    "La etiqueta ya está generada y no se pueden consultar nuevas tarifas");
        }

        return shippoService.buscarTarifasDesde(
                datos
        );
    }




    @Transactional
    public EtiquetaEnvio generarEtiquetaConRate(Usuario yo,Long pedidoId, EtiquetaEnvio datos,String rateId) {

        Pedido p= pedidoService.verPedidoSiPermite(yo, pedidoId);
        if (p == null) throw new RuntimeException("No tienes permiso");

        exigirEmpleadoAsignadoOAdmin(yo,p);

        validarDatosEnvio(datos);

        if (rateId == null|| rateId.isBlank()) {
            throw new RuntimeException("Falta la tarifa seleccionada");
        }


        EtiquetaEnvio e =etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);

        if (e == null) {

            e=new EtiquetaEnvio();
            e.setPedido(p);
            e.setModoTest(true);
            e.setCreadoEn(LocalDateTime.now());

        } else if (etiquetaYaGenerada(e)) {

            throw new RuntimeException("La etiqueta ya está generada y no puede generarse otra sobre la misma"
            );
        }

        copiarDatosBasicos(e,datos);


        try {
            ShippoService.ResultadoEtiqueta r =shippoService.generarEtiquetaDesdeConRate(e, rateId);

            e.setShippoShipmentId(r.shipmentId);
            e.setShippoTransactionId(r.transactionId);
            e.setCodigoSeguimiento(r.trackingNumber);
            e.setUrlPdf(r.labelUrl);
            e.setModoTest(r.test);
            e.setCreadoEn(r.creadaEn);

            e = etiquetaRepo.save(e);
            pedidoService.refrescarWorkflowDesdeReglasExternas(
                    p.getId(),
                    yo,
                    "Etiqueta de envío generada"
            );
            crearCheckpointsInicialesSiNoExisten(e);

            return e;

        } catch (Exception ex) {
            System.out.println("---------------------------------------");
            System.out.println("SHIPPO FALLÓ. TOCVA FALLBACK LOCAL.");
            System.out.println("ERROR -> " + ex.getMessage());
            System.out.println("---------------------------------------");

            return generarEtiquetaLocalFallback(p, e, ex.getMessage());
        }
    }

    @Transactional(readOnly= true)
    public List<TrackingCheckpoint> checkpointsSiPermite(Usuario yo, Long pedidoId) {

        Pedido p = pedidoService.verPedidoSiPermite(yo, pedidoId);
        if (p == null) return List.of();

        if (yo.getRol() == Rol.EMPLEADO) {
            if (p.getEmpleadoAsignado() ==null) return List.of();
            if (!p.getEmpleadoAsignado().getId().equals(yo.getId())) return List.of();
        }

        EtiquetaEnvio e = etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);
        if (e == null) return List.of();



        return checkpointRepo.findByEtiqueta_IdOrderByFechaAsc(e.getId());
    }




    private EtiquetaEnvio generarEtiquetaLocalFallback(Pedido pedido, EtiquetaEnvio e, String errorReal) {

        LocalDateTime ahora= LocalDateTime.now();


        String codigoDemo = "DEMO-" + pedido.getId() + "-"
                + ahora.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss", Locale.ROOT));

        e.setShippoShipmentId(null);
        e.setShippoTransactionId(null);
        e.setCodigoSeguimiento(codigoDemo);
        e.setUrlPdf("/demo/etiqueta/" + pedido.getId());
        e.setModoTest(true);
        e.setCreadoEn(ahora);
        e= etiquetaRepo.save(e);
        borrarCheckpointsExistentes(e);
        crearCheckpointsFallback(e, errorReal);
        return e;
    }




    private void borrarCheckpointsExistentes(EtiquetaEnvio e) {
        List<TrackingCheckpoint> existentes = checkpointRepo.findByEtiqueta_IdOrderByFechaAsc(e.getId());
        if (existentes != null && !existentes.isEmpty()) {
            checkpointRepo.deleteAll(existentes);
        }
    }




    private void crearCheckpointsFallback(EtiquetaEnvio etiqueta,String errorReal) {

        String qDestino;
        if (etiqueta.getCiudad() == null || etiqueta.getCiudad().isBlank()) {
            qDestino ="Madrid, ES";
        } else if (etiqueta.getProvincia() == null || etiqueta.getProvincia().isBlank()) {
            qDestino = etiqueta.getCiudad() + ", ES";
        } else {
            qDestino = etiqueta.getCiudad() + ", " + etiqueta.getProvincia() + ", ES";
        }


        crear(etiqueta,
                LocalDateTime.now().minusHours(5),
                "Etiqueta local generada",
                "El carrier externo  falló y la aplicación creó una etiqueta local de respaldo",
                "Puerto Real,Cádiz, ES");


        crear(etiqueta,
                LocalDateTime.now().minusHours(3),
                "En preparación",
                "Paquete registrado en modo local para no interrumpir  el flujo del pedido",
                "Puerto Real, Cádiz, ES");

        crear(etiqueta,
                LocalDateTime.now().minusHours(1),
                "En tránsito",
                "Seguimiento local activo. Último error del carrier:  " + recortar(errorReal, 220),
                "Sevilla, ES");

        crear(etiqueta,
                LocalDateTime.now(),
                "Cerca del destino",
                "Punto simulado cercano a la entrega final",
                qDestino);
    }

    private void crearCheckpointsInicialesSiNoExisten(EtiquetaEnvio etiqueta) {

        List<TrackingCheckpoint> existentes= checkpointRepo.findByEtiqueta_IdOrderByFechaAsc(etiqueta.getId());

        if (existentes !=null && !existentes.isEmpty()) return;


        String qDestino;
        if (etiqueta.getCiudad() == null || etiqueta.getCiudad().isBlank()) {
            qDestino = "Madrid, ES";
        } else if (etiqueta.getProvincia() == null || etiqueta.getProvincia().isBlank()) {
            qDestino = etiqueta.getCiudad() + ", ES";
        } else {
            qDestino = etiqueta.getCiudad() + ", " + etiqueta.getProvincia() + ", ES";
        }


        crear(etiqueta,
                LocalDateTime.now().minusHours(5),
                "Pedido preparado","En el punto de recogida (ESI UCA).",
                "Puerto Real, Cádiz, ES");

        crear(etiqueta,
                LocalDateTime.now().minusHours(3),
                "En tránsito","Clasificado en centro logístico.","Sevilla, ES");

        crear(etiqueta,
                LocalDateTime.now().minusHours(1),
                "En reparto","Repartidor asignado.",qDestino);

        crear(etiqueta,
                LocalDateTime.now(),"Cerca del destino","Llegando a la zona de entrega.",qDestino);
    }



    private void crear(EtiquetaEnvio etiqueta,LocalDateTime fecha,
                       String titulo,String detalle,String ciudadQuery) {

        TrackingCheckpoint c= new TrackingCheckpoint();
        c.setEtiqueta(etiqueta);
        c.setFecha(fecha);
        c.setTitulo(titulo);
        c.setDetalle(detalle);
        c.setCiudadQuery(ciudadQuery);


        try {
            GeocodingService.LatLon ll =geocodingService.geocodePrimero(ciudadQuery);
            c.setLat(ll.lat);
            c.setLon(ll.lon);
        } catch (Exception ex) {
            c.setLat(null);
            c.setLon(null);
        }



        checkpointRepo.save(c);
    }

    private boolean etiquetaYaGenerada(EtiquetaEnvio etiqueta){
        if (etiqueta == null){return false;}
        return tieneTexto(etiqueta.getCodigoSeguimiento())
                || tieneTexto(etiqueta.getUrlPdf())|| tieneTexto(etiqueta.getShippoShipmentId())
                || tieneTexto(etiqueta.getShippoTransactionId());
    }



    private void validarDatosEnvio(EtiquetaEnvio datos){
        if (datos== null){
            throw new RuntimeException("Faltan los datos del envío");
        }

        String nombre=limpiar(datos.getNombreDestinatario());

        String direccion= limpiar(datos.getDireccionEntrega());
        String codigoPostal=limpiar(datos.getCodigoPostal());

        String ciudad= limpiar(datos.getCiudad());
        String provincia=limpiar(datos.getProvincia());


        if (nombre.isBlank()|| nombre.length()> 100){
            throw new RuntimeException("El nombre del destinatario no es válido");
        }

        if (direccion.isBlank()|| direccion.length() > 500) {
            throw new RuntimeException(
                    "La dirección de entrega no es válida"
            );
        }


        if (!codigoPostal.matches("\\d{5}")){
            throw new RuntimeException("El código postal debe tener 5 números");
        }

        if (ciudad.isBlank() ||ciudad.length()> 50) {

            throw new RuntimeException(
                    "La ciudad no es válida"
            );
        }


        if (provincia.isBlank()|| provincia.length() > 80) {

            throw new RuntimeException(
                    "La provincia no es válida"
            );
        }

        datos.setNombreDestinatario(nombre);
        datos.setDireccionEntrega(direccion);
        datos.setCodigoPostal(codigoPostal);
        datos.setCiudad(ciudad);
        datos.setProvincia(provincia);

    }

    private boolean tieneTexto(String texto){
        return texto !=null && !texto.isBlank();
    }

    private String limpiar(String texto){
        if (texto ==null) {
            return "";
        }
        return texto.trim().replaceAll("\\s+"," ");       
    }

    private void copiarDatosBasicos(EtiquetaEnvio destino,EtiquetaEnvio origen) {
        destino.setNombreDestinatario(origen.getNombreDestinatario());
        destino.setDireccionEntrega(origen.getDireccionEntrega());
        destino.setCodigoPostal(origen.getCodigoPostal());
        destino.setCiudad(origen.getCiudad());
        destino.setProvincia(origen.getProvincia());
        destino.setPesoKg(origen.getPesoKg());
        destino.setLargoCm(origen.getLargoCm());
        destino.setAnchoCm(origen.getAnchoCm());
        destino.setAltoCm(origen.getAltoCm());
    }

    private void exigirEmpleadoAsignadoOAdmin(Usuario yo, Pedido p) {

        if (yo.getRol() ==Rol.ADMINISTRADOR) return;

        if (yo.getRol() != Rol.EMPLEADO) {
            throw new RuntimeException("Solo empleado/admin");
        }


        if (p.getEmpleadoAsignado() == null) {
            throw new RuntimeException("Pedido sin asignar");
        }

        if (!p.getEmpleadoAsignado().getId().equals(yo.getId())) {
            throw new RuntimeException("No es tu pedido asignado");
        }
    }





    private String recortar(String s, int max) {
        if (s== null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, max) + "...";
    }
}