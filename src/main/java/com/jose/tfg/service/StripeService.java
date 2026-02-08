package com.jose.tfg.service;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Pedido;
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


        if (pedido == null || pedido.getId() == null) {
            throw new IllegalArgumentException("Pedido nulo o sin id (no puedo mandar metadata a Stripe)");
        }

        String successUrl=baseUrl + successPath + "?session_id={CHECKOUT_SESSION_ID}";
        String cancelUrl= baseUrl + cancelPath;

        SessionCreateParams.Builder b = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT).setSuccessUrl(successUrl).setCancelUrl(cancelUrl);




        if (items != null) {
            for (CarritoItem it : items) {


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
                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                .setName(nombre + " (" + materialTxt + ")").build();

                SessionCreateParams.LineItem.PriceData price =
                        SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("eur")
                                .setUnitAmount(unitCents).setProductData(prod).build();

                SessionCreateParams.LineItem li =
                        SessionCreateParams.LineItem.builder().setQuantity((long) Math.max(1, it.getCantidad()))
                                .setPriceData(price).build();

                b.addLineItem(li);
            }
        }

        b.putMetadata("pedido_id",String.valueOf(pedido.getId()));

        return Session.create(b.build());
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
