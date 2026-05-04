package com.jose.tfg.repository;

import com.jose.tfg.model.GeocodeCache;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GeocodeCacheRepository extends JpaRepository<GeocodeCache, Long> {
    Optional<GeocodeCache> findByQueryNormalizada(String queryNormalizada);
}