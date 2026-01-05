package com.jose.tfg.repository;



import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.VisibilidadModelo;
import org.springframework.data.jpa.repository.JpaRepository;



import java.util.List;

public interface Modelo3dRepository extends JpaRepository<Modelo3d,Long> {


    List<Modelo3d> findByPropietarioId(Long propietarioId);



    List<Modelo3d> findByVisibilidad(VisibilidadModelo visibilidad);





}
