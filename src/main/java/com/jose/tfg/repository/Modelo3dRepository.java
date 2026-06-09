package com.jose.tfg.repository;



import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.VisibilidadModelo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface Modelo3dRepository extends JpaRepository<Modelo3d,Long> {




    List<Modelo3d> findByPropietarioIdAndEliminadoFalse(Long propietarioId);


    List<Modelo3d> findByVisibilidadAndEliminadoFalse(VisibilidadModelo visibilidad);


    // para evitar el LazyInitializationException lo suyo es traer el propietario ya inicializado
    @Query("select m from Modelo3d m left join fetch m.propietario where m.id = :id")
    Optional<Modelo3d> findByIdConPropietario(@Param("id") Long id);

}
