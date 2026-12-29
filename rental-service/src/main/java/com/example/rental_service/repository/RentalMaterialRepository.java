package com.example.rental_service.repository;

import com.example.rental_service.entity.RentalMaterial;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RentalMaterialRepository extends JpaRepository<RentalMaterial, Long> {

    List<RentalMaterial> findByActiveTrueOrderByNameAsc();

    List<RentalMaterial> findByActiveTrueAndCategoryIgnoreCaseOrderByNameAsc(String category);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM RentalMaterial m WHERE m.id = :id")
    Optional<RentalMaterial> findByIdForUpdate(@Param("id") Long id);
}
