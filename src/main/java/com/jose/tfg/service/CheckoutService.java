package com.jose.tfg.service;

import com.jose.tfg.model.*;
import com.jose.tfg.repository.PagoRepository;
import com.jose.tfg.repository.PedidoRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CheckoutService {

    private final CarritoService carritoService;
    private final PedidoRepository pedidoRepo;
    private final PagoRepository pagoRepo;
    private final StripeService stripeService;

    public CheckoutService(CarritoService carritoService, PedidoRepository pedidoRepo, PagoRepository pagoRepo,
                           StripeService stripeService){
        this.carritoService= carritoService;
        this.pedidoRepo =pedidoRepo;
        this.pagoRepo=pagoRepo;
        this.stripeService= stripeService;
    }


    public String iniciarPagoStripe(Usuario u) throws StripeException {

        List<CarritoItem> items= carritoService.listarItems(u);

        if (items == null || items.isEmpty()) {
            throw new RuntimeException("El carrito está vacío");
        }
        Pedido p =new Pedido();
        p.setCliente(u);

        p.setFechaCreacion(LocalDateTime.now());
        p.setEstado(PedidoEstado.PENDIENTE);

        BigDecimal total =BigDecimal.ZERO;


        for (CarritoItem it : items) {

            PedidoItem pi =new PedidoItem();

            pi.setPedido(p);

            pi.setModelo(it.getModelo());


            pi.setMaterial(it.getMaterial());

            pi.setCantidad(Math.max(1, it.getCantidad()));

            pi.setVolumenCm3(it.getVolumenCm3());


            pi.setPrecioUnitario(it.getPrecioUnitario());
            pi.setPrecioLinea(it.getPrecioLinea());

            pi.setConfiguracionJson(it.getConfiguracionJson());
            pi.setFechaCreacion(LocalDateTime.now());

            p.getItems().add(pi);


            if (it.getPrecioLinea() != null) total =total.add(it.getPrecioLinea());
        }


        p.setPrecioTotal(total);


        p= pedidoRepo.save(p);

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

    public Pedido confirmarPagoStripe(Usuario u,String sessionId) throws StripeException {


        if (sessionId == null || sessionId.isBlank()) {
            throw new RuntimeException("Falta session_id");
        }

        Pago pago =pagoRepo.findByReferencia(sessionId).orElse(null);

        if (pago== null) {
            throw new RuntimeException("No encuentro el pago para esa sesión");
        }

        Pedido pedido = pago.getPedido();


        if (pedido ==null || pedido.getCliente() ==null) {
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

            carritoService.vaciarCarrito(u);

            return pedido;
        }


        return pedido;
    }



    public void marcarCancelado(Usuario u,String sessionId) {

        if (sessionId ==null || sessionId.isBlank()) return;

        Pago pago =pagoRepo.findByReferencia(sessionId).orElse(null);

        if (pago == null) return;

        if (pago.getPedido() ==null || pago.getPedido().getCliente() == null) return;


        if (!pago.getPedido().getCliente().getId().equals(u.getId())) return;

        pago.setEstado(PagoEstado.CANCELADO);

        pago.setFechaActualizacion(LocalDateTime.now());
        pagoRepo.save(pago);
    }
}
