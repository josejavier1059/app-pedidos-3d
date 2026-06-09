package com.jose.tfg.service;
import com.jose.tfg.model.Material;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.ResolucionImpresion;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;




//PROVISIONAL solamente
// luego hay que sustituir heuristicos por parametros en application.properties
//hay que cambiar ademas el precio de todo ya que es inventado en su mayoria
@Service
public class CosteService {

    private final VolumenBlenderService volumenBlenderService;


    public CosteService(VolumenBlenderService volumenBlenderService) {
        this.volumenBlenderService = volumenBlenderService;
    }





    public BigDecimal calcularUnitarioDesdeVolumen(float vol, Material material, ResolucionImpresion resolucion, boolean soportes) {

        if (material == null) return null;
        if (vol <=0.0f) return null;

        float factorRes = 1.0f;

        if (resolucion == ResolucionImpresion.BAJA) factorRes =0.90f;
        if (resolucion == ResolucionImpresion.MEDIA) factorRes= 1.00f;
        if (resolucion == ResolucionImpresion.ALTA) factorRes =1.25f;

        float factorSoportes = soportes ? 1.18f : 1.0f;

        BigDecimal precioCm3 = material.getPrecioPorCm3();

        if (precioCm3 == null) {
            precioCm3 = new BigDecimal("0.35");
        }

        BigDecimal base= precioCm3.multiply(new BigDecimal(String.valueOf(vol)));

        BigDecimal total =base
                .multiply(new BigDecimal(String.valueOf(factorRes)))
                .multiply(new BigDecimal(String.valueOf(factorSoportes)))
                .add(new BigDecimal("1.20"));

        return total.setScale(2, RoundingMode.HALF_UP);
    }


    public BigDecimal calcularLinea(BigDecimal unitario, int cantidad) {
        if (unitario == null) return null;
        if (cantidad < 1) cantidad =1;
        return unitario.multiply(new BigDecimal(cantidad)).setScale(2, RoundingMode.HALF_UP);
    }


    public BigDecimal calcularVolumenEfectivoCm3(Modelo3d modelo,String configJson) {

        if (modelo == null) return null;

        return volumenBlenderService.calcularVolumen(modelo,configJson);
    }



}
