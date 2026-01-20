package com.jose.tfg.repository;
import com.jose.tfg.model.CarritoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;




public interface CarritoItemRepository extends JpaRepository<CarritoItem,Long> {


    List<CarritoItem> findByCarrito_IdOrderByFechaCreacionDesc(Long carritoId);

}
