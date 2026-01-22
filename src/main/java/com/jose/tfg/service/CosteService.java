package com.jose.tfg.service;
import com.jose.tfg.model.Material;
import com.jose.tfg.model.ResolucionImpresion;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;




//PROVISIONAL solamente
// luego hay que sustituir heuristicos por parametros en application.properties
//hay que cambiar ademas el precio de todo ya que es inventado en su mayoria
@Service
public class CosteService {

    public BigDecimal calcularUnitario(Float volumenBaseCm3, Material material, ResolucionImpresion resolucion, boolean soportes, String configJson) {

        if (material == null) return null;

        float vol =(volumenBaseCm3 != null ? volumenBaseCm3 : 15.0f);
        float scale=sacarScale(configJson);
        if (scale > 0.01f) {
            vol=(float)(vol * Math.pow(scale, 3));
        }


        float factorOps= 1.0f;

        if (configJson != null) {
            String j = configJson.toLowerCase();
            if (j.contains("hollow")) factorOps *=0.72f;
            if (j.contains("cut")) factorOps *=0.88f;
            if (j.contains("punch")) factorOps *= 0.95f;
        }

        float factorRes = 1.0f;
        if (resolucion == ResolucionImpresion.BAJA) factorRes =0.90f;
        if (resolucion == ResolucionImpresion.MEDIA) factorRes= 1.00f;
        if (resolucion == ResolucionImpresion.ALTA) factorRes =1.25f;

        float factorSoportes = (soportes ? 1.18f : 1.0f);

        BigDecimal precioCm3 = material.getPrecioPorCm3();
        if (precioCm3 == null) precioCm3 = new BigDecimal("0.35");

        BigDecimal base= precioCm3.multiply(new BigDecimal(String.valueOf(vol)));
        BigDecimal total =base
                .multiply(new BigDecimal(String.valueOf(factorOps)))
                .multiply(new BigDecimal(String.valueOf(factorRes)))
                .multiply(new BigDecimal(String.valueOf(factorSoportes)));


        total =total.add(new BigDecimal("1.20"));

        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularLinea(BigDecimal unitario, int cantidad) {
        if (unitario == null) return null;
        if (cantidad < 1) cantidad =1;
        return unitario.multiply(new BigDecimal(cantidad)).setScale(2, RoundingMode.HALF_UP);
    }




    public BigDecimal calcularVolumenEfectivoCm3(Float volumenBaseCm3,String configJson) {



        float vol =(volumenBaseCm3 != null ? volumenBaseCm3 : 15.0f);

        float scale=sacarScale(configJson);

        if (scale >0.01f) {
            vol=(float)(vol * Math.pow(scale, 3));
        }


        float factorOps= 1.0f;

        if (configJson != null) {

            String j=configJson.toLowerCase();
            if (j.contains("hollow")) factorOps *=0.72f;
            if (j.contains("cut")) factorOps *=0.88f;

            if (j.contains("punch")) factorOps *= 0.95f;

        }




        vol= vol *factorOps;

        return new BigDecimal(String.valueOf(vol)).setScale(2, RoundingMode.HALF_UP);
    }






    private float sacarScale(String json) {

        if (json == null) return 1.0f;


        int p =json.indexOf("\"scale\"");

        if (p < 0) p=json.indexOf("scale");

        if (p < 0) return 1.0f;

        int c = json.indexOf(":", p);

        if (c < 0) return 1.0f;

        int fin =c + 1;
        while (fin < json.length() && (json.charAt(fin) == ' ')) fin++;

        StringBuilder num =new StringBuilder();
        while (fin < json.length()) {
            char ch= json.charAt(fin);

            if ((ch >= '0' && ch <= '9') || ch == '.' || ch == '-') {
                num.append(ch);
                fin++;
            } else break;

        }

        try {
            float v = Float.parseFloat(num.toString());
            if (v < 0.05f) v =1.0f;
            return v;
        } catch (Exception e) {
            return 1.0f;
        }
    }
}
