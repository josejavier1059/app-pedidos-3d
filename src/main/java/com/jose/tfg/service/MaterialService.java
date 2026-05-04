package com.jose.tfg.service;
import com.jose.tfg.model.Material;
import com.jose.tfg.repository.MaterialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;



@Service
public class MaterialService {

    private final MaterialRepository materialRepository;

    public MaterialService(MaterialRepository materialRepository) {
        this.materialRepository=materialRepository;
    }



    @Transactional(readOnly = true)
    public List<Material> listarOrdenados() {
        List<Material> lista= materialRepository.findAll();
        lista.sort(Comparator
                .comparing((Material m) -> m.getTipo() != null ? m.getTipo() : "")
                .thenComparing(m -> m.getColor() != null ? m.getColor() : ""));
        return lista;

    }

    @Transactional
    public Material actualizarMaterial(Long materialId,Double stockGramos,BigDecimal precioPorCm3) {

        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new RuntimeException("Material no encontrado"));

        if (stockGramos == null) {

            throw new RuntimeException("Debes indicar el stock");

        }

        double stockLimpio= Math.max(0d, stockGramos);

        material.setStockGramos((float) stockLimpio);

        if (precioPorCm3 != null) {
            if (precioPorCm3.compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("El precio no puede ser negativo");
            }

            material.setPrecioPorCm3(precioPorCm3.setScale(2, RoundingMode.HALF_UP));
        }


        return materialRepository.save(material);
    }
}