package com.jose.tfg.service;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoItem;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class StripeService {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @Value("${stripe.public-key}")
    private String publicKey;


    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${stripe.success-path}")
    private String successPath;



    @Value("${stripe.cancel-path}")
    private String cancelPath;

    @PostConstruct
    private void init() {

        Stripe.apiKey = secretKey;


        if (baseUrl != null && baseUrl.endsWith("/")) {
            baseUrl =baseUrl.substring(0, baseUrl.length() - 1);
        }



        if (successPath != null && !successPath.startsWith("/")) {
            successPath= "/" + successPath;
        }



        if (cancelPath != null && !cancelPath.startsWith("/")) {
            cancelPath = "/" + cancelPath;
        }
    }



    public String getPublicKey() {
        return publicKey;
    }

    public Session crearCheckoutSession(Pedido pedido,List<CarritoItem> items) throws StripeException {

        SessionCreateParams.Builder b = crearBuilderBase(pedido, true);

        if (items != null) {
            for (CarritoItem it : items) {
                addLineaDesdeCarrito(b, it);
            }

        }


        return Session.create(b.build());
    }

    public Session crearCheckoutSessionDesdePedido(Pedido pedido) throws StripeException {

        SessionCreateParams.Builder b =crearBuilderBase(pedido, false);


        if (pedido.getItems() != null) {
            for (PedidoItem it : pedido.getItems()) {
                addLineaDesdePedidoItem(b, it);
            }
        }


        return Session.create(b.build());
    }

    private SessionCreateParams.Builder crearBuilderBase(Pedido pedido, boolean vieneDelCarrito) {



        if (pedido == null || pedido.getId() == null) {
            throw new IllegalArgumentException("Pedido nulo o sin id");
        }


        String successUrl =baseUrl + successPath + "?session_id={CHECKOUT_SESSION_ID}";

        String cancelUrl=baseUrl + cancelPath + "?pedido_id=" + pedido.getId();
        if (!vieneDelCarrito) {
            cancelUrl +="&reintento=1";
        }



        SessionCreateParams.Builder b = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl);

        b.putMetadata("pedido_id", String.valueOf(pedido.getId()));



        return b;
    }




    private void addLineaDesdeCarrito(SessionCreateParams.Builder b, CarritoItem it) {

        BigDecimal unit =it.getPrecioUnitario();


        if (unit== null && it.getPrecioLinea() != null && it.getCantidad() > 0) {
            unit = it.getPrecioLinea().divide(new BigDecimal(it.getCantidad()), 2, RoundingMode.HALF_UP);
        }


        if (unit ==null) unit =new BigDecimal("1.00");

        long unitCents = unit.multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();


        String nombre =(it.getModelo() != null && it.getModelo().getNombre() != null)
                ? it.getModelo().getNombre()
                : "Modelo 3D";

        String materialTxt= "-";
        if (it.getMaterial() != null) {
            materialTxt = it.getMaterial().getTipo() + " " + it.getMaterial().getColor();
        }



        SessionCreateParams.LineItem.PriceData.ProductData prod=
                SessionCreateParams.LineItem.PriceData.ProductData.builder().setName(nombre + " (" + materialTxt + ")").build();

        SessionCreateParams.LineItem.PriceData price =
                SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency("eur")
                        .setUnitAmount(unitCents).setProductData(prod).build();

        SessionCreateParams.LineItem li=
                SessionCreateParams.LineItem.builder().setQuantity((long) Math.max(1, it.getCantidad()))
                        .setPriceData(price).build();

        b.addLineItem(li);


    }



    private void addLineaDesdePedidoItem(SessionCreateParams.Builder b,PedidoItem it) {



        BigDecimal unit =it.getPrecioUnitario();

        if (unit== null && it.getPrecioLinea() !=null && it.getCantidad() > 0) {
            unit = it.getPrecioLinea().divide(new BigDecimal(it.getCantidad()), 2, RoundingMode.HALF_UP);

        }

        if (unit ==null) unit =new BigDecimal("1.00");


        long unitCents= unit.multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();

        String nombre =(it.getModelo() != null && it.getModelo().getNombre() != null)
                ? it.getModelo().getNombre()
                : "Modelo 3D";



        String materialTxt= "-";
        if (it.getMaterial() != null) {
            materialTxt = it.getMaterial().getTipo() + " " + it.getMaterial().getColor();
        }

        SessionCreateParams.LineItem.PriceData.ProductData prod=
                SessionCreateParams.LineItem.PriceData.ProductData.builder().setName(nombre + " (" + materialTxt + ")").build();

        SessionCreateParams.LineItem.PriceData price =
                SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency("eur")
                        .setUnitAmount(unitCents).setProductData(prod).build();

        SessionCreateParams.LineItem li =
                SessionCreateParams.LineItem.builder()
                        .setQuantity((long) Math.max(1, it.getCantidad())).setPriceData(price).build();


        b.addLineItem(li);
    }


    public Session recuperarSession(String sessionId) throws StripeException {
        if (sessionId ==null || sessionId.isBlank()) return null;
        return Session.retrieve(sessionId);
    }

    public boolean sessionEstaPagada(Session s) {
        if (s == null) return false;
        String st= s.getPaymentStatus();
        return st != null && st.equalsIgnoreCase("paid");
    }
}