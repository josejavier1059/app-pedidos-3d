package com.jose.tfg.service;



import com.jose.tfg.model.*;
import com.jose.tfg.repository.CarritoItemRepository;
import com.jose.tfg.repository.CarritoRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CarritoService {

    private final CarritoRepository repoCarrito;

    private final CarritoItemRepository repoItem;

    public CarritoService(CarritoRepository repoCarrito,CarritoItemRepository repoItem) {
        this.repoCarrito=repoCarrito;
        this.repoItem=repoItem;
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

    public List<CarritoItem> listarItems(Usuario usuario) {

        Carrito c=obtenerOCrear(usuario);


        return repoItem.findByCarrito_IdOrderByFechaCreacionDesc(c.getId());
    }

    public void borrarItem(Usuario usuario, Long itemId) {

        CarritoItem it = repoItem.findById(itemId).orElse(null);

        if (it == null) return;


        if (it.getCarrito() == null || it.getCarrito().getUsuario() == null) return;

        if (!it.getCarrito().getUsuario().getId().equals(usuario.getId())) return;

        repoItem.delete(it);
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
                           java.math.BigDecimal precioUnit,java.math.BigDecimal precioLinea) {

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
