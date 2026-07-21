package com.jose.tfg.service;

import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Pago;
import com.jose.tfg.model.PagoEstado;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.PedidoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.PagoRepository;
import com.jose.tfg.repository.PedidoRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jose.tfg.model.EtiquetaEnvio;
import com.jose.tfg.repository.EtiquetaEnvioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CheckoutService {

    private final CarritoService carritoService;
    private final PedidoRepository pedidoRepo;
    private final PagoRepository pagoRepo;
    private final StripeService stripeService;
    private final PedidoService pedidoService;
    private final EtiquetaEnvioRepository etiquetaRepo;
    public CheckoutService(CarritoService carritoService, PedidoRepository pedidoRepo, PagoRepository pagoRepo,
            StripeService stripeService, PedidoService pedidoService,EtiquetaEnvioRepository etiquetaRepo
    ) {
        this.carritoService= carritoService;
        this.pedidoRepo =pedidoRepo;
        this.pagoRepo=pagoRepo;
        this.stripeService= stripeService;
        this.pedidoService = pedidoService;
        this.etiquetaRepo=etiquetaRepo;
    }

    @Transactional(rollbackFor =StripeException.class)
    public String iniciarPagoStripe(Usuario u,
            String nombreDestinatario,String direccionEntrega,
            String codigoPostal,String ciudad,String provincia) throws StripeException {

        if (u == null) {
            throw new RuntimeException("Usuario no válido");
        }

        nombreDestinatario=limpiar(nombreDestinatario);
        direccionEntrega=limpiar(direccionEntrega);

        codigoPostal=limpiar(codigoPostal);
        ciudad=limpiar(ciudad);
        provincia=limpiar(provincia);

        if (nombreDestinatario.length()> 100) {
            throw new RuntimeException(
                    "El nombre del destinatario es demasiado largo");
        }

        if (direccionEntrega.length() >500) {
            throw new RuntimeException("La dirección de entrega es demasiado larga");
        }


        if (ciudad.length()> 50) {
            throw new RuntimeException(
                    "La ciudad no puede superar los 50 caracteres"
            );
        }

        if (provincia.length()>80) {
            throw new RuntimeException(
                    "La provincia no puede superar los 80 caracteres");
        }

        if (nombreDestinatario.isBlank()) {

            throw new RuntimeException("Falta el nombre del destinatario");}

        if (direccionEntrega.isBlank()) {
            throw new RuntimeException("Falta la dirección de entrega");
        }

        if (!codigoPostal.matches("\\d{5}")) {

            throw new RuntimeException("El código postal debe tener 5 números"
            );
        }

        if (ciudad.isBlank() || provincia.isBlank()) {
            throw new RuntimeException(
                    "Faltan la ciudad o la provincia");
        }

        List<CarritoItem> items =carritoService.recalcularItems(u);

        if (items == null || items.isEmpty()) {
            throw new RuntimeException("El carrito está vacío");
        }

        Pedido p =new Pedido();
        p.setCliente(u);
        p.setFechaCreacion(LocalDateTime.now());
        p.setEstado(PedidoEstado.PENDIENTE);

        BigDecimal total =BigDecimal.ZERO;

        for (CarritoItem it : items) {


            if (it.getModelo()== null || it.getModelo().isEliminado()) {
                throw new RuntimeException("Hay un modelo del carrito que ya no está disponible");
            }



            if (it.getVolumenCm3() == null || it.getVolumenCm3() <=0) {
                throw new RuntimeException("Hay productos del carrito sin volumen calculado");
            }

            BigDecimal precioUnit = it.getPrecioUnitario();
            BigDecimal precioLinea =it.getPrecioLinea();



            if (precioUnit == null || precioLinea == null) {
                throw new RuntimeException("Hay productos del carrito sin precio válido");
            }


            PedidoItem pi= new PedidoItem();
            pi.setPedido(p);
            pi.setModelo(it.getModelo());
            pi.setMaterial(it.getMaterial());
            pi.setCantidad(Math.max(1, it.getCantidad()));
            pi.setVolumenCm3(it.getVolumenCm3());
            pi.setPrecioUnitario(precioUnit);
            pi.setPrecioLinea(precioLinea);
            pi.setConfiguracionJson(it.getConfiguracionJson());
            pi.setFechaCreacion(LocalDateTime.now());
            p.getItems().add(pi);
            total = total.add(precioLinea);


        }

        p.setPrecioTotal(total);
        p= pedidoRepo.save(p);

        EtiquetaEnvio envio=new EtiquetaEnvio();

        envio.setPedido(p);
        envio.setNombreDestinatario(nombreDestinatario);
        envio.setDireccionEntrega(direccionEntrega);
        envio.setCodigoPostal(codigoPostal);
        envio.setCiudad(ciudad);
        envio.setProvincia(provincia);
        envio.setModoTest(true);
        envio.setCreadoEn(LocalDateTime.now());
        etiquetaRepo.save(envio);

        Pago pago =new Pago();
        pago.setPedido(p);
        pago.setImporte(total);
        pago.setMoneda("EUR");
        pago.setProveedor("STRIPE");
        pago.setEstado(PagoEstado.PENDIENTE);
        pago.setFechaCreacion(LocalDateTime.now());
        pago.setFechaActualizacion(LocalDateTime.now());
        pago =pagoRepo.save(pago);

        Session session =stripeService.crearCheckoutSession(p, items);

        pago.setReferencia(session.getId());
        pago.setFechaActualizacion(LocalDateTime.now());
        pagoRepo.save(pago);

        return session.getUrl();
    }

    public String reintentarPagoStripe(Usuario u,Long pedidoId) throws StripeException {

        Pedido pedido=pedidoRepo.findByIdConItems(pedidoId).orElse(null);


        if (pedido == null) {
            throw new RuntimeException("Pedido no encontrado");
        }


        if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(u.getId())) {
            throw new RuntimeException("Ese pedido no es tuyo");
        }

        if (pedido.getEstado() == PedidoEstado.CANCELADO || pedido.getEstado() == PedidoEstado.ENVIADO) {
            throw new RuntimeException("Ese pedido ya no admite pago");
        }

        Pago pago =pagoRepo.findTopByPedido_IdOrderByFechaCreacionDesc(pedidoId).orElse(null);



        if (pago != null && pago.getEstado() == PagoEstado.PAGADO) {
            throw new RuntimeException("Ese pedido ya está pagado");
        }

        Session session = stripeService.crearCheckoutSessionDesdePedido(pedido);



        if (pago == null) {
            pago = new Pago();
            pago.setPedido(pedido);
            pago.setImporte(pedido.getPrecioTotal());
            pago.setMoneda("EUR");
            pago.setProveedor("STRIPE");
            pago.setEstado(PagoEstado.PENDIENTE);
            pago.setFechaCreacion(LocalDateTime.now());
        }


        pago.setReferencia(session.getId());
        pago.setEstado(PagoEstado.PENDIENTE);
        pago.setFechaActualizacion(LocalDateTime.now());
        pagoRepo.save(pago);

        return session.getUrl();
    }



    @Transactional
    public void marcarCheckoutCancelado(Usuario u, Long pedidoId, String sessionId) {

        if (u == null) return;
        if (pedidoId == null) return;

        Pedido pedido = pedidoRepo.findByIdConItems(pedidoId).orElse(null);
        if (pedido == null) return;

        if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(u.getId())) {
            return;
        }

        Pago pago =null;

        if (sessionId != null && !sessionId.isBlank()) {
            pago = pagoRepo.findByReferencia(sessionId).orElse(null);
        }

        if (pago== null) {
            pago = pagoRepo.findTopByPedido_IdOrderByFechaCreacionDesc(pedidoId).orElse(null);
        }

        if (pago != null) {
            if (pago.getEstado() == PagoEstado.PAGADO) {
                return;
            }

            pago.setEstado(PagoEstado.CANCELADO);
            pago.setFechaActualizacion(LocalDateTime.now());
            pagoRepo.save(pago);
        }



        pedidoService.refrescarWorkflowDesdeReglasExternas(
                pedido.getId(),
                u,
                "Pago cancelado por el usuario"
        );

    }

    public Pedido confirmarPagoStripe(Usuario u, String sessionId) throws StripeException {

        if (sessionId == null || sessionId.isBlank()) {
            throw new RuntimeException("Falta session_id");
        }

        Pago pago =pagoRepo.findByReferencia(sessionId).orElse(null);

        if (pago== null) {
            throw new RuntimeException("No encuentro el pago para esa sesión");
        }

        Pedido pedido = pago.getPedido();

        if (pedido ==null || pedido.getCliente() == null) {
            throw new RuntimeException("Pago sin pedido asociado");
        }

        if (!pedido.getCliente().getId().equals(u.getId())) {
            throw new RuntimeException("Ese pago no es tuyo");
        }

        Session s=stripeService.recuperarSession(sessionId);

        if (stripeService.sessionEstaPagada(s)) {

            pago.setEstado(PagoEstado.PAGADO);
            pago.setFechaActualizacion(LocalDateTime.now());
            pagoRepo.save(pago);

            pedidoService.refrescarWorkflowDesdeReglasExternas(
                    pedido.getId(),
                    u,
                    "Pago confirmado correctamente"
            );

            carritoService.vaciarCarrito(u);

            return pedidoRepo.findById(pedido.getId()).orElse(pedido);
        }

        return pedido;
    }

    public void marcarCancelado(Usuario u, String sessionId) {

        if (sessionId == null || sessionId.isBlank()) return;

        Pago pago =pagoRepo.findByReferencia(sessionId).orElse(null);

        if (pago == null) return;
        if (pago.getPedido() ==null || pago.getPedido().getCliente() == null) return;
        if (!pago.getPedido().getCliente().getId().equals(u.getId())) return;

        pago.setEstado(PagoEstado.CANCELADO);
        pago.setFechaActualizacion(LocalDateTime.now());
        pagoRepo.save(pago);

        pedidoService.refrescarWorkflowDesdeReglasExternas(
                pago.getPedido().getId(),
                u,
                "Pago cancelado"
        );
    }

    private String limpiar(String texto){
        if (texto == null) {
            return "";
        }
        return texto.trim().replaceAll("\\s+"," ");
    }
}