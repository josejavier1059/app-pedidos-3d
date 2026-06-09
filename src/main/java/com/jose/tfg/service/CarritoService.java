package com.jose.tfg.service;

import com.jose.tfg.model.Carrito;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Material;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.ResolucionImpresion;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.CarritoItemRepository;
import com.jose.tfg.repository.CarritoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CarritoService {

    private final CarritoRepository repoCarrito;
    private final CarritoItemRepository repoItem;
    private final CosteService costeService;

    public CarritoService(CarritoRepository repoCarrito,CarritoItemRepository repoItem, CosteService costeService) {
        this.repoCarrito=repoCarrito;
        this.repoItem=repoItem;
        this.costeService = costeService;
    }

    public Carrito obtenerOCrear(Usuario usuario) {

        Carrito c=repoCarrito.findByUsuario_Id(usuario.getId()).orElse(null);

        if (c == null) {
            c =new Carrito();
            c.setUsuario(usuario);
            c.setFechaCreacion(LocalDateTime.now());
            c.setFechaMod(LocalDateTime.now());
            c=repoCarrito.save(c);
        }

        return c;
    }



    public List<CarritoItem> recalcularItems(Usuario usuario) {

        Carrito c =obtenerOCrear(usuario);
        List<CarritoItem> items = repoItem.findByCarrito_IdOrderByFechaCreacionDesc(c.getId());

        boolean huboCambios = false;

        for (CarritoItem it : items) {

            if (it.getModelo() == null || it.getModelo().isEliminado()) {
                repoItem.delete(it);
                huboCambios = true;
            }
        }

        if (huboCambios) {

            c.setFechaMod(LocalDateTime.now());
            repoCarrito.save(c);

        }

        return repoItem.findByCarrito_IdOrderByFechaCreacionDesc(c.getId());
    }

    public void actualizarCantidad(Usuario usuario,Long itemId, int cantidadNueva) {

        CarritoItem it =repoItem.findById(itemId).orElse(null);

        if (it == null) return;
        if (it.getCarrito() == null || it.getCarrito().getUsuario() == null) return;
        if (!it.getCarrito().getUsuario().getId().equals(usuario.getId())) return;

        if (cantidadNueva < 1) cantidadNueva =1;

        it.setCantidad(cantidadNueva);

        BigDecimal precioLinea =costeService.calcularLinea(it.getPrecioUnitario(),cantidadNueva);
        it.setPrecioLinea(precioLinea);

        repoItem.save(it);

        Carrito c = it.getCarrito();
        c.setFechaMod(LocalDateTime.now());
        repoCarrito.save(c);
    }

    public void borrarItem(Usuario usuario, Long itemId) {

        CarritoItem it =repoItem.findById(itemId).orElse(null);

        if (it == null) return;
        if (it.getCarrito() == null || it.getCarrito().getUsuario() == null) return;
        if (!it.getCarrito().getUsuario().getId().equals(usuario.getId())) return;


        Carrito c= it.getCarrito();

        repoItem.delete(it);

        c.setFechaMod(LocalDateTime.now());

        repoCarrito.save(c);
    }

    public void vaciarCarrito(Usuario usuario) {

        Carrito c=obtenerOCrear(usuario);

        List<CarritoItem> items =repoItem.findByCarrito_IdOrderByFechaCreacionDesc(c.getId());

        if (items == null || items.isEmpty()) return;

        repoItem.deleteAll(items);

        c.setFechaMod(LocalDateTime.now());
        repoCarrito.save(c);
    }

    public void anadirItem(Usuario usuario,Modelo3d modelo, Material material, int cantidad,boolean soportes,
                           ResolucionImpresion resolucion,Float volumenFinal, String configJson,
                           BigDecimal precioUnit, BigDecimal precioLinea) {

        if (modelo == null || modelo.isEliminado()) {
            throw new RuntimeException("Este modelo ya no está disponible");
        }


        Carrito c=obtenerOCrear(usuario);

        CarritoItem it =new CarritoItem();
        it.setCarrito(c);
        it.setModelo(modelo);
        it.setMaterial(material);

        if (cantidad < 1) cantidad =1;

        it.setCantidad(cantidad);
        it.setSoportes(soportes);
        it.setResolucion(resolucion);
        it.setVolumenCm3(volumenFinal);
        it.setConfiguracionJson(configJson);
        it.setPrecioUnitario(precioUnit);
        it.setPrecioLinea(precioLinea);
        it.setFechaCreacion(LocalDateTime.now());

        repoItem.save(it);

        c.setFechaMod(LocalDateTime.now());
        repoCarrito.save(c);
    }

}
